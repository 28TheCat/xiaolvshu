package com.xiaohongshu.userrelation.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.response.PageResponse;
import com.xiaohongshu.common.util.DateUtils;
import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.userrelation.constant.MQConstants;
import com.xiaohongshu.userrelation.constant.RedisKeyConstants;
import com.xiaohongshu.userrelation.domain.dataobject.FollowingDO;
import com.xiaohongshu.userrelation.domain.mapper.FollowingDOMapper;
import com.xiaohongshu.userrelation.enums.LuaResultEnum;
import com.xiaohongshu.userrelation.enums.ResponseCodeEnum;
import com.xiaohongshu.userrelation.model.dto.FollowUserMqDTO;
import com.xiaohongshu.userrelation.model.vo.FindFollowingListReqVO;
import com.xiaohongshu.userrelation.model.vo.FindFollowingUserRspVO;
import com.xiaohongshu.userrelation.model.vo.FindFansListReqVO;
import com.xiaohongshu.userrelation.model.vo.FindFansUserRspVO;
import com.xiaohongshu.userrelation.rpc.UserRpcService;
import com.xiaohongshu.userrelation.service.UserRelationService;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.concurrent.CompletableFuture;
import java.util.UUID;

/** Stores follow relationships in two sorted-set indexes ordered by follow time. */
@Service
public class UserRelationServiceImpl implements UserRelationService {

    private static final Logger log = LoggerFactory.getLogger(UserRelationServiceImpl.class);

    private static final DefaultRedisScript<Long> FOLLOW_CHECK_AND_ADD_SCRIPT =
            createScript("lua/follow_check_and_add.lua");
    private static final DefaultRedisScript<Long> FOLLOW_ADD_AND_EXPIRE_SCRIPT =
            createScript("lua/follow_add_and_expire.lua");
    private static final DefaultRedisScript<Long> FOLLOW_BATCH_ADD_AND_EXPIRE_SCRIPT =
            createScript("lua/follow_batch_add_and_expire.lua");
    private static final DefaultRedisScript<Long> FOLLOWING_CACHE_SYNC_SCRIPT =
            createScript("lua/following_cache_sync.lua");
    private static final DefaultRedisScript<Long> UNFOLLOW_CHECK_AND_REMOVE_SCRIPT =
            createScript("lua/unfollow_check_and_remove.lua");

    private final StringRedisTemplate redis;
    private final UserRpcService users;
    private final FollowingDOMapper followingDOMapper;
    private final RocketMQTemplate rocketMQTemplate;
    private final RetryTemplate retryTemplate;

    public UserRelationServiceImpl(StringRedisTemplate redis,
                                   UserRpcService users,
                                   FollowingDOMapper followingDOMapper,
                                   RocketMQTemplate rocketMQTemplate) {
        this(redis, users, followingDOMapper, rocketMQTemplate, new RetryTemplate());
    }

    @Autowired
    public UserRelationServiceImpl(StringRedisTemplate redis,
                                   UserRpcService users,
                                   FollowingDOMapper followingDOMapper,
                                   RocketMQTemplate rocketMQTemplate,
                                   RetryTemplate retryTemplate) {
        this.redis = redis;
        this.users = users;
        this.followingDOMapper = followingDOMapper;
        this.rocketMQTemplate = rocketMQTemplate;
        this.retryTemplate = retryTemplate;
    }

    @Override
    public void follow(String followerId, String followedId) {
        requireDistinctUsers(followerId, followedId);
        persistFollow(followerId, followedId);
    }

    @Override
    public void follow(String followerId, String followedId, String authorization) {
        requireDistinctUsers(followerId, followedId);
        users.findById(authorization, Long.parseLong(followedId));
        persistFollow(followerId, followedId);
    }

    private void persistFollow(String followerId, String followedId) {
        long followedAt = DateUtils.toTimestamp(LocalDateTime.now());
        String followingKey = followingKey(followerId);
        String followersKey = followersKey(followedId);
        String outboxEvent = buildRelationOutboxEvent(MQConstants.TAG_FOLLOW,
                relationMessage(followerId, followedId, followedAt));
        Long result = executeFollowScript(
                FOLLOW_CHECK_AND_ADD_SCRIPT, followingKey, followersKey,
                followedId, followerId, followedAt, outboxEvent);
        if (result == null) {
            throw new IllegalStateException("关注关系 Lua 脚本未返回结果");
        }
        LuaResultEnum luaResult = LuaResultEnum.fromResultCode(result);
        switch (luaResult) {
            case FOLLOWING_LIST_NOT_EXISTS -> rebuildFollowingCacheAndRetry(
                    followerId, followedId, followingKey, followersKey, followedAt, outboxEvent);
            case FOLLOW_ADDED -> {
                // Redis cache hit: the Lua script completed both ZSET updates.
            }
            case FOLLOWING_COUNT_LIMIT -> throw new BizException(ResponseCodeEnum.FOLLOWING_COUNT_LIMIT);
            case FOLLOW_ALREADY_EXISTS -> throw new BizException(ResponseCodeEnum.ALREADY_FOLLOWED);
            case FOLLOW_EVENT_STALE -> throw new BizException(ResponseCodeEnum.ALREADY_FOLLOWED);
        }
    }

    private FollowUserMqDTO relationMessage(String followerId, String followedId, long eventTime) {
        FollowUserMqDTO message = new FollowUserMqDTO();
        message.setFollowerId(followerId);
        message.setFollowedId(followedId);
        message.setEventTime(eventTime);
        return message;
    }

    private String buildRelationOutboxEvent(String tag, FollowUserMqDTO message) {
        String destination = MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW + ":" + tag;
        try {
            message.setEventId(UUID.randomUUID().toString());
            String payload = JsonUtils.toJsonString(message);
            return JsonUtils.toJsonString(new RelationMqOutboxEvent(message.getEventId(), destination,
                    relationOrderKey(message.getFollowerId(), message.getFollowedId()), payload));
        } catch (Exception serializationFailure) {
            throw new IllegalStateException(String.format(
                    "构建用户关系 MQ outbox 事件失败, topic: %s, tag: %s, followerId: %s, followedId: %s",
                    MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW, tag,
                    message.getFollowerId(), message.getFollowedId()), serializationFailure);
        }
    }

    private record RelationMqOutboxEvent(String eventId, String destination, String orderKey, String payload) {}

    private void rebuildFollowingCacheAndRetry(String followerId,
                                               String followedId,
                                               String followingKey,
                                               String followersKey,
                                               long followedAt,
                                               String outboxEvent) {
        List<FollowingDO> existingFollows = followingDOMapper.selectByUserId(Long.parseLong(followerId));
        if (existingFollows == null || existingFollows.isEmpty()) {
            Long result = executeFollowScript(
                    FOLLOW_ADD_AND_EXPIRE_SCRIPT, followingKey, followersKey,
                    followedId, followerId, followedAt, outboxEvent);
            handleFollowResult(result);
            return;
        }

        List<Object> batchArguments = new ArrayList<>(1 + existingFollows.size() * 2);
        batchArguments.add(Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS));
        for (FollowingDO following : existingFollows) {
            batchArguments.add(Long.toString(following.getFollowingUserId()));
            long score = following.getCreateTime() == null
                    ? 0L
                    : DateUtils.toTimestamp(following.getCreateTime());
            batchArguments.add(Long.toString(score));
        }
        Long inserted = redis.execute(
                FOLLOW_BATCH_ADD_AND_EXPIRE_SCRIPT,
                List.of(followingKey),
                batchArguments.toArray());
        if (inserted == null) {
            throw new IllegalStateException("批量回填关注列表 Lua 脚本未返回结果");
        }

        Long retryResult = executeFollowScript(
                FOLLOW_CHECK_AND_ADD_SCRIPT, followingKey, followersKey,
                followedId, followerId, followedAt, outboxEvent);
        handleFollowResult(retryResult);
    }

    private Long executeFollowScript(DefaultRedisScript<Long> script,
                                     String followingKey,
                                     String followersKey,
                                     String followedId,
                                     String followerId,
                                     long followedAt,
                                     String outboxEvent) {
        return redis.execute(
                script,
                List.of(followingKey, followersKey,
                        RedisKeyConstants.buildRelationEventKey(followerId, followedId),
                        RedisKeyConstants.RELATION_MQ_OUTBOX_KEY),
                followedId,
                followerId,
                Long.toString(followedAt),
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS),
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS),
                outboxEvent);
    }

    private void handleFollowResult(Long result) {
        if (result == null) {
            throw new IllegalStateException("关注关系 Lua 脚本未返回结果");
        }
        LuaResultEnum luaResult = LuaResultEnum.fromResultCode(result);
        switch (luaResult) {
            case FOLLOW_ADDED -> {
                // Relationship indexes and the durable send event were written atomically.
            }
            case FOLLOWING_COUNT_LIMIT -> throw new BizException(ResponseCodeEnum.FOLLOWING_COUNT_LIMIT);
            case FOLLOW_ALREADY_EXISTS -> throw new BizException(ResponseCodeEnum.ALREADY_FOLLOWED);
            case FOLLOW_EVENT_STALE -> throw new BizException(ResponseCodeEnum.ALREADY_FOLLOWED);
            case FOLLOWING_LIST_NOT_EXISTS -> throw new IllegalStateException("关注列表缓存回填后仍不存在");
        }
    }

    private static DefaultRedisScript<Long> createScript(String path) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(path));
        script.setResultType(Long.class);
        return script;
    }

    private static String relationOrderKey(String followerId, String followedId) {
        return followerId + ":" + followedId;
    }

    @Override
    public void unfollow(String followerId, String followedId) {
        requireDistinctUsers(followerId, followedId);
        removeFollowAndPublish(followerId, followedId);
    }

    @Override
    public void unfollow(String followerId, String followedId, String authorization) {
        requireValidUnfollowTarget(followerId, followedId);
        if (users.findById(authorization, Long.parseLong(followedId)) == null) {
            throw new BizException(ResponseCodeEnum.FOLLOW_USER_NOT_EXISTED);
        }
        removeFollowAndPublish(followerId, followedId);
    }

    private void removeFollowAndPublish(String followerId, String followedId) {
        long unfollowedAt = DateUtils.toTimestamp(LocalDateTime.now());
        String followingKey = followingKey(followerId);
        String followersKey = followersKey(followedId);
        String outboxEvent = buildRelationOutboxEvent(MQConstants.TAG_UNFOLLOW,
                relationMessage(followerId, followedId, unfollowedAt));
        Long removed = executeUnfollowScript(followerId, followedId, followingKey, followersKey,
                unfollowedAt, outboxEvent);
        if (removed == null) {
            throw new IllegalStateException("取关关系 Lua 脚本未返回结果");
        }
        if (removed == LuaResultEnum.FOLLOWING_LIST_NOT_EXISTS.getResultCode()) {
            List<FollowingDO> followingRecords = followingDOMapper.selectByUserId(Long.parseLong(followerId));
            if (followingRecords == null || followingRecords.isEmpty()) {
                throw new BizException(ResponseCodeEnum.NOT_FOLLOWED);
            }
            rebuildFollowingCache(followingKey, followingRecords);
            removed = executeUnfollowScript(followerId, followedId, followingKey, followersKey,
                    unfollowedAt, outboxEvent);
        }
        if (removed == null) {
            throw new IllegalStateException("取关关系 Lua 脚本回填后未返回结果");
        }
        if (removed > 0) return;
        LuaResultEnum result = LuaResultEnum.fromResultCode(removed);
        if (result == LuaResultEnum.NOT_FOLLOWED) {
            throw new BizException(ResponseCodeEnum.NOT_FOLLOWED);
        }
        if (result == LuaResultEnum.FOLLOW_EVENT_STALE) {
            throw new IllegalStateException("取关事件早于 Redis 中已记录的关系事件");
        }
    }

    private Long executeUnfollowScript(String followerId, String followedId,
                                      String followingKey, String followersKey, long unfollowedAt,
                                      String outboxEvent) {
        return redis.execute(UNFOLLOW_CHECK_AND_REMOVE_SCRIPT,
                List.of(followingKey, followersKey,
                        RedisKeyConstants.buildRelationEventKey(followerId, followedId),
                        RedisKeyConstants.RELATION_MQ_OUTBOX_KEY),
                Long.toString(unfollowedAt), followedId, followerId,
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS),
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS), outboxEvent);
    }

    private void rebuildFollowingCache(String followingKey, List<FollowingDO> followingRecords) {
        List<Object> arguments = new ArrayList<>(1 + followingRecords.size() * 2);
        arguments.add(Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS));
        for (FollowingDO following : followingRecords) {
            arguments.add(Long.toString(following.getFollowingUserId()));
            long score = following.getCreateTime() == null
                    ? 0L
                    : DateUtils.toTimestamp(following.getCreateTime());
            arguments.add(Long.toString(score));
        }
        Long rebuilt = redis.execute(FOLLOW_BATCH_ADD_AND_EXPIRE_SCRIPT,
                List.of(followingKey), arguments.toArray());
        if (rebuilt == null) {
            throw new IllegalStateException("取关前关注列表缓存回填脚本未返回结果");
        }
    }

    private void requireValidUnfollowTarget(String followerId, String followedId) {
        String validFollowerId = requireUserId(followerId);
        String validFollowedId = requireUserId(followedId);
        if (Objects.equals(validFollowerId, validFollowedId)) {
            throw new BizException(ResponseCodeEnum.CANT_UNFOLLOW_YOUR_SELF);
        }
    }

    @Override
    public List<String> getFollowing(String userId, long offset, long limit) {
        String validUserId = requireUserId(userId);
        String key = followingKey(validUserId);
        Long cachedCount = redis.opsForZSet().zCard(key);
        if (cachedCount != null && cachedCount > 0) {
            return readPage(key, offset, limit);
        }

        if (offset < 0 || limit < 1 || limit > 100) {
            throw new IllegalArgumentException("offset 须大于等于 0，limit 须在 1 到 100 之间");
        }
        List<FollowingDO> records = followingDOMapper.selectPageByUserId(
                Long.parseLong(validUserId), offset, limit);
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        CompletableFuture.runAsync(() -> syncFollowingList2Redis(Long.parseLong(validUserId)))
                .exceptionally(exception -> {
                    log.warn("异步同步用户关注列表缓存失败, userId: {}", validUserId, exception);
                    return null;
                });
        return records.stream().map(record -> record.getFollowingUserId().toString()).toList();
    }

    @Override
    public List<String> getFollowers(String userId, long offset, long limit) {
        return readPage(followersKey(userId), offset, limit);
    }

    @Override
    public List<FindUserByIdRspDTO> getFollowingUsers(
            String userId, long offset, long limit, String authorization) {
        return resolveUserProfiles(getFollowing(userId, offset, limit), authorization);
    }

    @Override
    public List<FindUserByIdRspDTO> getFollowerUsers(
            String userId, long offset, long limit, String authorization) {
        return resolveUserProfiles(getFollowers(userId, offset, limit), authorization);
    }

    private List<FindUserByIdRspDTO> resolveUserProfiles(List<String> userIds, String authorization) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = userIds.stream().map(Long::valueOf).toList();
        List<FindUserByIdRspDTO> profiles = users.findByIds(authorization, ids);
        return profiles == null ? List.of() : profiles;
    }

    @Override
    public long countFollowing(String userId) {
        String validUserId = requireUserId(userId);
        String key = followingKey(validUserId);
        if (Boolean.FALSE.equals(redis.hasKey(key))) {
            return followingDOMapper.countByUserId(Long.parseLong(validUserId));
        }
        Long count = redis.opsForZSet().zCard(key);
        return count == null ? 0L : count;
    }

    @Override
    public List<FindUserByIdRspDTO> findUsersByIds(
            String authorization, List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        List<FindUserByIdRspDTO> profiles = users.findByIds(authorization, userIds);
        return profiles == null ? List.of() : profiles;
    }

    /** 查询关注列表 */
    @Override
    public PageResponse<FindFollowingUserRspVO> findFollowingList(FindFollowingListReqVO request) {
        if (request == null || request.getUserId() == null || request.getUserId() <= 0
                || request.getPageNo() == null || request.getPageNo() <= 0) {
            throw new IllegalArgumentException("用户 ID 和页码必须为正数");
        }

        Long userId = request.getUserId();
        long pageNo = request.getPageNo();
        long pageSize = 10L;
        long offset = PageResponse.getOffset(pageNo, pageSize);
        String userIdValue = userId.toString();
        long total = countFollowing(userIdValue);
        if (pageNo > PageResponse.getTotalPage(total, pageSize)) {
            return PageResponse.success(null, pageNo, total, pageSize);
        }

        List<Long> followingUserIds = getFollowing(userIdValue, offset, pageSize)
                .stream().map(Long::valueOf).toList();
        List<FindFollowingUserRspVO> data = followingUserIds.isEmpty()
                ? null
                : mapFollowingUsers(followingUserIds);
        return PageResponse.success(data, pageNo, total, pageSize);
    }

    /** 查询粉丝列表 */
    @Override
    public PageResponse<FindFansUserRspVO> findFansList(FindFansListReqVO request) {
        if (request == null || request.getUserId() == null || request.getUserId() <= 0
                || request.getPageNo() == null || request.getPageNo() <= 0) {
            throw new IllegalArgumentException("用户 ID 和页码必须为正数");
        }

        Long userId = request.getUserId();
        long pageNo = request.getPageNo();
        long pageSize = 10L;
        long offset = PageResponse.getOffset(pageNo, pageSize);
        String key = RedisKeyConstants.buildFollowersListKey(userId.toString());
        Long cachedCount = redis.opsForZSet().zCard(key);
        long total = cachedCount == null ? 0L : cachedCount;
        List<FindFansUserRspVO> data = null;

        if (total > 0) {
            if (pageNo > PageResponse.getTotalPage(total, pageSize)) {
                return PageResponse.success(null, pageNo, total, pageSize);
            }
            Set<String> cachedIds = redis.opsForZSet().reverseRange(key, offset, offset + pageSize - 1);
            if (cachedIds != null && !cachedIds.isEmpty()) {
                data = mapFansUsers(cachedIds.stream().map(Long::valueOf).toList());
            }
        } else {
            total = followingDOMapper.countByFansUserId(userId);
            if (pageNo > PageResponse.getTotalPage(total, pageSize)) {
                return PageResponse.success(null, pageNo, total, pageSize);
            }
            List<FollowingDO> records = followingDOMapper.selectPageByFansUserId(userId, offset, pageSize);
            if (records != null && !records.isEmpty()) {
                data = mapFansUsers(records.stream().map(FollowingDO::getFollowingUserId).toList());
            }
        }
        return PageResponse.success(data, pageNo, total, pageSize);
    }

    @Override
    public boolean isFollowing(Long userId, Long targetUserId) {
        if (userId == null || targetUserId == null || userId <= 0 || targetUserId <= 0) return false;
        Double cached = redis.opsForZSet().score(followingKey(userId.toString()), targetUserId.toString());
        return cached != null || followingDOMapper.countFollowingTarget(userId, targetUserId) > 0;
    }

    @Override
    public long countFollowers(String userId) {
        String validUserId = requireUserId(userId);
        String key = followersKey(validUserId);
        if (Boolean.FALSE.equals(redis.hasKey(key))) {
            return followingDOMapper.countByFansUserId(Long.parseLong(validUserId));
        }
        Long count = redis.opsForZSet().zCard(key);
        return count == null ? 0L : count;
    }

    @Override
    public PageResponse<FindFollowingUserRspVO> findMutualFollows(Long userId, long pageNo) {
        if (userId == null || userId <= 0 || pageNo <= 0) {
            throw new IllegalArgumentException("用户 ID 和页码必须为正数");
        }
        List<Long> mutual = new ArrayList<>();
        for (long offset = 0; ; offset += 100) {
            List<Long> page = getFollowing(userId.toString(), offset, 100).stream().map(Long::valueOf).toList();
            mutual.addAll(page.stream().filter(id -> isFollowing(id, userId)).toList());
            if (page.size() < 100) break;
        }
        long pageSize = 10;
        long offset = PageResponse.getOffset(pageNo, pageSize);
        List<FindFollowingUserRspVO> users = offset >= mutual.size() ? List.of()
                : mapFollowingUsers(mutual.subList((int) offset, (int) Math.min(offset + pageSize, mutual.size())));
        return PageResponse.success(users, pageNo, mutual.size(), pageSize);
    }

    private List<FindFansUserRspVO> mapFansUsers(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        Map<Long, FindUserByIdRspDTO> profiles = findUsersByIds(StpUtil.getTokenValue(), userIds).stream()
                .collect(Collectors.toMap(FindUserByIdRspDTO::id, Function.identity(), (first, ignored) -> first));
        return userIds.stream().map(profiles::get)
                .filter(Objects::nonNull)
                .map(profile -> FindFansUserRspVO.builder()
                        .userId(profile.id()).avatar(profile.avatar())
                        .nickname(profile.nickName()).introduction(profile.introduction()).build())
                .toList();
    }

    private List<FindFollowingUserRspVO> mapFollowingUsers(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
            Map<Long, FindUserByIdRspDTO> profiles =
                    findUsersByIds(StpUtil.getTokenValue(), userIds).stream()
                        .collect(Collectors.toMap(
                                    FindUserByIdRspDTO::id,
                                Function.identity(), (first, ignored) -> first));
        return userIds.stream().map(profiles::get)
                .filter(Objects::nonNull)
                .map(profile -> FindFollowingUserRspVO.builder()
                        .userId(profile.id()).avatar(profile.avatar())
                        .nickname(profile.nickName()).introduction(profile.introduction()).build())
                .toList();
    }

    /** 从数据库全量回填关注列表；Lua 会在 Redis 中已有并发写入时保留现有缓存。 */
    private void syncFollowingList2Redis(Long userId) {
        List<FollowingDO> records = followingDOMapper.selectByUserId(userId);
        if (records == null || records.isEmpty()) {
            return;
        }

        List<Object> arguments = new ArrayList<>(1 + records.size() * 2);
        List<String> keys = new ArrayList<>(1 + records.size());
        keys.add(RedisKeyConstants.buildFollowingListKey(userId.toString()));
        arguments.add(Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS));
        for (FollowingDO following : records) {
            keys.add(RedisKeyConstants.buildRelationEventKey(
                    userId.toString(), following.getFollowingUserId().toString()));
            arguments.add(Long.toString(following.getFollowingUserId()));
            long score = following.getCreateTime() == null
                    ? 0L
                    : DateUtils.toTimestamp(following.getCreateTime());
            arguments.add(Long.toString(score));
        }

        Long result = redis.execute(FOLLOWING_CACHE_SYNC_SCRIPT, keys, arguments.toArray());
        if (result == null) {
            throw new IllegalStateException("全量同步关注列表缓存 Lua 脚本未返回结果");
        }
        log.debug("全量同步关注列表缓存完成, userId: {}, count: {}, applied: {}",
                userId, records.size(), result > 0);
    }

    private List<String> readPage(String key, long offset, long limit) {
        if (offset < 0 || limit < 1 || limit > 100) {
            throw new IllegalArgumentException("offset 须大于等于 0，limit 须在 1 到 100 之间");
        }
        Set<String> members = redis.opsForZSet().reverseRange(key, offset, offset + limit - 1);
        return members == null ? List.of() : List.copyOf(members);
    }

    private String followingKey(String userId) {
        return RedisKeyConstants.buildFollowingListKey(requireUserId(userId));
    }

    private String followersKey(String userId) {
        return RedisKeyConstants.buildFollowersListKey(requireUserId(userId));
    }

    private void requireDistinctUsers(String followerId, String followedId) {
        if (Objects.equals(requireUserId(followerId), requireUserId(followedId))) {
            throw new BizException(ResponseCodeEnum.CANT_FOLLOW_YOUR_SELF);
        }
    }

    private String requireUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        return userId;
    }
}
