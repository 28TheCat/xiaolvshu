package com.xiaohongshu.userrelation.service.impl;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.util.DateUtils;
import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.userrelation.constant.MQConstants;
import com.xiaohongshu.userrelation.constant.RedisKeyConstants;
import com.xiaohongshu.userrelation.domain.dataobject.FollowingDO;
import com.xiaohongshu.userrelation.domain.mapper.FollowingDOMapper;
import com.xiaohongshu.userrelation.enums.LuaResultEnum;
import com.xiaohongshu.userrelation.enums.ResponseCodeEnum;
import com.xiaohongshu.userrelation.model.dto.FollowUserMqDTO;
import com.xiaohongshu.userrelation.rpc.UserRpcService;
import com.xiaohongshu.userrelation.service.UserRelationService;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Stores follow relationships in two sorted-set indexes ordered by follow time. */
@Service
public class UserRelationServiceImpl implements UserRelationService {

    private static final Logger log = LoggerFactory.getLogger(UserRelationServiceImpl.class);
    private static final int MQ_SEND_MAX_ATTEMPTS = 3;

    private static final DefaultRedisScript<Long> FOLLOW_CHECK_AND_ADD_SCRIPT =
            createScript("lua/follow_check_and_add.lua");
    private static final DefaultRedisScript<Long> FOLLOW_ADD_AND_EXPIRE_SCRIPT =
            createScript("lua/follow_add_and_expire.lua");
    private static final DefaultRedisScript<Long> FOLLOW_BATCH_ADD_AND_EXPIRE_SCRIPT =
            createScript("lua/follow_batch_add_and_expire.lua");

    private final StringRedisTemplate redis;
    private final UserRpcService users;
    private final FollowingDOMapper followingDOMapper;
    private final RocketMQTemplate rocketMQTemplate;

    public UserRelationServiceImpl(StringRedisTemplate redis,
                                   UserRpcService users,
                                   FollowingDOMapper followingDOMapper,
                                   RocketMQTemplate rocketMQTemplate) {
        this.redis = redis;
        this.users = users;
        this.followingDOMapper = followingDOMapper;
        this.rocketMQTemplate = rocketMQTemplate;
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
        Long result = executeFollowScript(
                FOLLOW_CHECK_AND_ADD_SCRIPT, followingKey, followersKey,
                followedId, followerId, followedAt);
        if (result == null) {
            throw new IllegalStateException("关注关系 Lua 脚本未返回结果");
        }
        LuaResultEnum luaResult = LuaResultEnum.fromResultCode(result);
        switch (luaResult) {
            case FOLLOWING_LIST_NOT_EXISTS -> rebuildFollowingCacheAndRetry(
                    followerId, followedId, followingKey, followersKey, followedAt);
            case FOLLOW_ADDED -> {
                // Redis cache hit: the Lua script completed both ZSET updates.
            }
            case FOLLOWING_COUNT_LIMIT -> throw new BizException(ResponseCodeEnum.FOLLOWING_COUNT_LIMIT);
            case FOLLOW_ALREADY_EXISTS -> throw new BizException(ResponseCodeEnum.ALREADY_FOLLOWED);
        }
        sendFollowMessage(followerId, followedId, followedAt);
    }

    private void sendFollowMessage(String followerId, String followedId, long followedAt) {
        FollowUserMqDTO message = new FollowUserMqDTO();
        message.setFollowerId(followerId);
        message.setFollowedId(followedId);
        message.setEventTime(followedAt);
        sendRelationMessage(MQConstants.TAG_FOLLOW, message);
    }

    private void sendRelationMessage(String tag, FollowUserMqDTO message) {
        String destination = MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW + ":" + tag;
        try {
            String messageBody = JsonUtils.toJsonString(message);
            Message<String> mqMessage = MessageBuilder.withPayload(messageBody).build();
            sendRelationMessageAttempt(destination, tag, message, mqMessage, 1);
        } catch (Exception exception) {
            log.error("构建用户关系 MQ 消息失败, topic: {}, tag: {}, followerId: {}, followedId: {}",
                    MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW, tag,
                    message.getFollowerId(), message.getFollowedId(), exception);
        }
    }

    private void sendRelationMessageAttempt(String destination, String tag, FollowUserMqDTO event,
                                            Message<String> mqMessage, int attempt) {
        try {
            rocketMQTemplate.asyncSend(destination, mqMessage, new SendCallback() {
                @Override
                public void onSuccess(SendResult sendResult) {
                    log.info("异步发送用户关系 MQ 成功, topic: {}, tag: {}, msgId: {}, attempt: {}",
                            MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW, tag, sendResult.getMsgId(), attempt);
                }

                @Override
                public void onException(Throwable exception) {
                    retryRelationMessage(destination, tag, event, mqMessage, attempt, exception);
                }
            });
        } catch (RuntimeException exception) {
            retryRelationMessage(destination, tag, event, mqMessage, attempt, exception);
        }
    }

    private void retryRelationMessage(String destination, String tag, FollowUserMqDTO event,
                                     Message<String> mqMessage, int attempt, Throwable failure) {
        if (attempt < MQ_SEND_MAX_ATTEMPTS) {
            log.warn("用户关系 MQ 发送失败，准备重试, tag: {}, nextAttempt: {}",
                    tag, attempt + 1, failure);
            sendRelationMessageAttempt(destination, tag, event, mqMessage, attempt + 1);
            return;
        }
        log.error("用户关系 MQ 重试仍失败, topic: {}, tag: {}, followerId: {}, followedId: {}, attempts: {}",
                MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW, tag,
                event.getFollowerId(), event.getFollowedId(), attempt, failure);
    }

    private void rebuildFollowingCacheAndRetry(String followerId,
                                               String followedId,
                                               String followingKey,
                                               String followersKey,
                                               long followedAt) {
        List<FollowingDO> existingFollows = followingDOMapper.selectByUserId(Long.parseLong(followerId));
        if (existingFollows == null || existingFollows.isEmpty()) {
            Long result = executeFollowScript(
                    FOLLOW_ADD_AND_EXPIRE_SCRIPT, followingKey, followersKey,
                    followedId, followerId, followedAt);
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
                followedId, followerId, followedAt);
        handleFollowResult(retryResult);
    }

    private Long executeFollowScript(DefaultRedisScript<Long> script,
                                     String followingKey,
                                     String followersKey,
                                     String followedId,
                                     String followerId,
                                     long followedAt) {
        return redis.execute(
                script,
                List.of(followingKey, followersKey),
                followedId,
                followerId,
                Long.toString(followedAt),
                Long.toString(RedisKeyConstants.RELATION_CACHE_TTL_SECONDS));
    }

    private void handleFollowResult(Long result) {
        if (result == null) {
            throw new IllegalStateException("关注关系 Lua 脚本未返回结果");
        }
        LuaResultEnum luaResult = LuaResultEnum.fromResultCode(result);
        switch (luaResult) {
            case FOLLOW_ADDED -> {
                // Follow relationship was written to Redis.
            }
            case FOLLOWING_COUNT_LIMIT -> throw new BizException(ResponseCodeEnum.FOLLOWING_COUNT_LIMIT);
            case FOLLOW_ALREADY_EXISTS -> throw new BizException(ResponseCodeEnum.ALREADY_FOLLOWED);
            case FOLLOWING_LIST_NOT_EXISTS -> throw new IllegalStateException("关注列表缓存回填后仍不存在");
        }
    }

    private static DefaultRedisScript<Long> createScript(String path) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(path));
        script.setResultType(Long.class);
        return script;
    }

    @Override
    public void unfollow(String followerId, String followedId) {
        requireDistinctUsers(followerId, followedId);
        Long removed = redis.opsForZSet().remove(followingKey(followerId), followedId);
        redis.opsForZSet().remove(followersKey(followedId), followerId);
        if (removed != null && removed > 0) {
            FollowUserMqDTO message = new FollowUserMqDTO();
            message.setFollowerId(followerId);
            message.setFollowedId(followedId);
            message.setEventTime(DateUtils.toTimestamp(LocalDateTime.now()));
            sendRelationMessage(MQConstants.TAG_UNFOLLOW, message);
        }
    }

    @Override
    public List<String> getFollowing(String userId, long offset, long limit) {
        return readPage(followingKey(userId), offset, limit);
    }

    @Override
    public List<String> getFollowers(String userId, long offset, long limit) {
        return readPage(followersKey(userId), offset, limit);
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
