package com.xiaohongshu.comment.service.impl;

import com.xiaohongshu.comment.enums.ResponseCodeEnum;
import com.xiaohongshu.comment.api.PublishCommentRequest;
import com.xiaohongshu.comment.api.ReplyCommentRequest;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.mapper.TCommentLikeMapper;
import com.xiaohongshu.comment.model.dataobject.TComment;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import com.xiaohongshu.comment.model.dto.CommentLikeEvent;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.constant.RedisKeyConstants;
import com.xiaohongshu.comment.retry.SendMqRetryHelper;
import com.xiaohongshu.comment.rpc.DistributedIdGeneratorRpcService;
import com.xiaohongshu.comment.service.CommentService;
import com.xiaohongshu.comment.model.vo.FindChildCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.FindChildCommentPageListReqVO;
import com.xiaohongshu.comment.model.vo.FindCommentPageListReqVO;
import com.xiaohongshu.comment.model.vo.FindCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.DeleteCommentReqVO;
import com.xiaohongshu.comment.model.vo.EditCommentReqVO;
import com.xiaohongshu.comment.model.vo.TopCommentReqVO;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.response.PageResponse;
import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.FindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchFindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.AddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchAddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.model.dto.req.FindUsersByIdsReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.note.api.NoteClient;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.UUID;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.task.TaskExecutor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.DefaultTypedTuple;
import java.time.Duration;
import java.util.concurrent.locks.LockSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 评论业务实现。 */
@Service
public class CommentServiceImpl implements CommentService {

    /** 评论详情进程内缓存；Redis 仍作为跨实例共享缓存。 */
    private static final Cache<Long, FindCommentItemRspVO> LOCAL_COMMENT_CACHE = Caffeine.newBuilder()
            .initialCapacity(10_000)
            .maximumSize(10_000)
            .expireAfterWrite(1, TimeUnit.HOURS)
            .build();

    private final TCommentMapper commentMapper;
    private final TCommentLikeMapper commentLikeMapper;
    private final ObjectProvider<SendMqRetryHelper> sendMqRetryHelperProvider;
    private final KeyValueFeignApi keyValueFeignApi;
    private final UserFeignApi userFeignApi;
    private final NoteClient noteClient;
    private final StringRedisTemplate redisTemplate;
    private final DistributedIdGeneratorRpcService distributedIdGeneratorRpcService;
    private final TaskExecutor mqExecutor;

    public CommentServiceImpl(TCommentMapper commentMapper,
                              TCommentLikeMapper commentLikeMapper,
                              ObjectProvider<SendMqRetryHelper> sendMqRetryHelperProvider,
                              KeyValueFeignApi keyValueFeignApi,
                              UserFeignApi userFeignApi,
                              NoteClient noteClient,
                              StringRedisTemplate redisTemplate,
                              DistributedIdGeneratorRpcService distributedIdGeneratorRpcService,
                              @Qualifier("mqExecutor") TaskExecutor mqExecutor) {
        this.commentMapper = commentMapper;
        this.commentLikeMapper = commentLikeMapper;
        this.sendMqRetryHelperProvider = sendMqRetryHelperProvider;
        this.keyValueFeignApi = keyValueFeignApi;
        this.userFeignApi = userFeignApi;
        this.noteClient = noteClient;
        this.redisTemplate = redisTemplate;
        this.distributedIdGeneratorRpcService = distributedIdGeneratorRpcService;
        this.mqExecutor = mqExecutor;
    }

    @Override
    public void likeComment(long commentId) {
        long userId = UserContext.requireUserId();
        if (commentMapper.selectByPrimaryKey(commentId) == null) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        }
        if (!enqueueLikeEvent(userId, commentId, CommentLikeEvent.Action.LIKE,
                "lua/comment_like_check_and_add.lua")) {
            throw new BizException(ResponseCodeEnum.COMMENT_ALREADY_LIKED);
        }
    }

    private boolean enqueueLikeEvent(long userId, long commentId, CommentLikeEvent.Action action, String scriptPath) {
        ensureUserLikeStateLoaded(userId);
        String userLikeKey = RedisKeyConstants.buildUserCommentLikeKey(userId);
        String bloomKey = RedisKeyConstants.buildBloomUserCommentLikeKey(userId);
        Long bloomHit = checkCommentLikeBloom(bloomKey, commentId);
        if (action == CommentLikeEvent.Action.LIKE && Long.valueOf(1L).equals(bloomHit)
                && redisTemplate.opsForZSet().score(userLikeKey, Long.toString(commentId)) != null) {
            return false;
        }
        boolean rebuildBloom = action == CommentLikeEvent.Action.LIKE && (bloomHit == null || bloomHit < 0L);
        long occurredAt = System.currentTimeMillis();
        CommentLikeEvent event = new CommentLikeEvent(UUID.randomUUID(), userId, commentId, action, occurredAt);
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource(scriptPath));
        script.setResultType(Long.class);
        Long result = redisTemplate.execute(script,
                List.of(userLikeKey,
                        RedisKeyConstants.COMMENT_LIKE_OUTBOX_KEY,
                        RedisKeyConstants.COMMENT_LIKE_OUTBOX_SEQUENCE_KEY),
                Long.toString(commentId), JsonUtils.toJsonString(event), Long.toString(occurredAt));
        if (result == null) throw new IllegalStateException("评论点赞事件写入 outbox 失败");
        if (result == 1L && action == CommentLikeEvent.Action.LIKE) {
            addCommentLikeToBloom(bloomKey, commentId);
            if (rebuildBloom) scheduleBloomRebuild(userId, bloomKey);
        }
        return result == 1L;
    }

    private Long checkCommentLikeBloom(String bloomKey, long commentId) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("lua/bloom_comment_like_exists.lua"));
        script.setResultType(Long.class);
        try {
            return redisTemplate.execute(script, List.of(bloomKey), Long.toString(commentId));
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    private void addCommentLikeToBloom(String bloomKey, long commentId) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("lua/bloom_comment_like_add.lua"));
        script.setResultType(Long.class);
        try {
            redisTemplate.execute(script, List.of(bloomKey), Long.toString(commentId),
                    Long.toString(ThreadLocalRandom.current().nextLong(60 * 60, 2 * 60 * 60)));
        } catch (RuntimeException unavailable) {
            // Keep the already accepted Redis outbox event; Bloom is only an optimization.
        }
    }

    private void rebuildCommentLikeBloom(long userId, String bloomKey) {
        try {
            LinkedHashSet<String> commentIds = new LinkedHashSet<>();
            List<Long> persisted = commentLikeMapper.selectCommentIdsByUserId(userId);
            if (persisted != null) persisted.stream().map(String::valueOf).forEach(commentIds::add);
            Set<String> queued = redisTemplate.opsForZSet().range(
                    RedisKeyConstants.buildUserCommentLikeKey(userId), 0, -1);
            if (queued != null) commentIds.addAll(queued);
            if (commentIds.isEmpty()) return;
            DefaultRedisScript<Long> script = new DefaultRedisScript<>();
            script.setLocation(new ClassPathResource("lua/bloom_batch_add_comment_like_and_expire.lua"));
            script.setResultType(Long.class);
            List<String> arguments = new ArrayList<>(commentIds);
            arguments.add(Long.toString(ThreadLocalRandom.current().nextLong(60 * 60, 2 * 60 * 60)));
            redisTemplate.execute(script, List.of(bloomKey), arguments.toArray());
        } catch (RuntimeException unavailable) {
            // The exact Redis state and database remain authoritative if Bloom rebuilding fails.
        }
    }

    private void scheduleBloomRebuild(long userId, String bloomKey) {
        try {
            mqExecutor.execute(() -> rebuildCommentLikeBloom(userId, bloomKey));
        } catch (RuntimeException rejected) {
            // The exact Redis state and database fallback remain available if the pool is busy.
        }
    }

    private void ensureUserLikeStateLoaded(long userId) {
        String loadedKey = RedisKeyConstants.buildUserCommentLikeLoadedKey(userId);
        if (Boolean.TRUE.equals(redisTemplate.hasKey(loadedKey))) return;
        String lockKey = RedisKeyConstants.buildUserCommentLikeLoadLockKey(userId);
        String lockToken = UUID.randomUUID().toString();
        for (int attempt = 0; attempt < 200; attempt++) {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, lockToken, Duration.ofSeconds(60));
            if (Boolean.TRUE.equals(acquired)) {
                try {
                    if (Boolean.TRUE.equals(redisTemplate.hasKey(loadedKey))) return;
                    List<Long> existingIds = commentLikeMapper.selectCommentIdsByUserId(userId);
                    if (existingIds != null && !existingIds.isEmpty()) {
                        String userLikeKey = RedisKeyConstants.buildUserCommentLikeKey(userId);
                        existingIds.forEach(id -> redisTemplate.opsForZSet().add(userLikeKey, id.toString(), 0D));
                    }
                    redisTemplate.opsForValue().set(loadedKey, "1");
                    return;
                } finally {
                    redisTemplate.execute(new DefaultRedisScript<>(
                            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
                            Long.class), List.of(lockKey), lockToken);
                }
            }
            if (Boolean.TRUE.equals(redisTemplate.hasKey(loadedKey))) return;
            LockSupport.parkNanos(Duration.ofMillis(50).toNanos());
            if (Thread.currentThread().isInterrupted()) {
                throw new IllegalStateException("等待评论点赞状态初始化被中断");
            }
        }
        throw new IllegalStateException("初始化评论点赞状态超时");
    }

    @Override
    public void unlikeComment(long commentId) {
        long userId = UserContext.requireUserId();
        if (commentMapper.selectByPrimaryKey(commentId) == null) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        }
        ensureUserLikeStateLoaded(userId);
        String bloomKey = RedisKeyConstants.buildBloomUserCommentLikeKey(userId);
        Long bloomResult = checkCommentLikeBloom(bloomKey, commentId);
        boolean redisSaysLiked = redisTemplate.opsForZSet().score(
                RedisKeyConstants.buildUserCommentLikeKey(userId), Long.toString(commentId)) != null;
        if (bloomResult != null && bloomResult == 0L && !redisSaysLiked) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_LIKED);
        }
        if ((bloomResult == null || bloomResult < 0L) && !redisSaysLiked
                && !commentLikeMapper.existsByUserIdAndCommentId(userId, commentId)) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_LIKED);
        }
        if (!enqueueLikeEvent(userId, commentId, CommentLikeEvent.Action.UNLIKE,
                "lua/comment_unlike_check_and_remove.lua")) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_LIKED);
        }
        if (bloomResult == null || bloomResult < 0L) scheduleBloomRebuild(userId, bloomKey);
    }

    /*
     * Comment like state is kept in Redis and durably queued in the same Lua call.
     * The batch consumer is the only writer for the MySQL relation and counters.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(DeleteCommentReqVO request) {
        long commentId = request.commentId();
        TComment comment = commentMapper.selectByPrimaryKey(commentId);
        if (comment == null) throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        if (!Objects.equals(UserContext.requireUserId(), comment.getUserId())) {
            throw new BizException(ResponseCodeEnum.COMMENT_CANT_OPERATE);
        }

        // 正文在 Cassandra，元数据在 MySQL；远程删除失败时回滚本地事务。
        if (comment.getContentUuid() != null && !comment.getContentUuid().isBlank()) {
            var response = keyValueFeignApi.deleteCommentContent(new DeleteCommentContentReqDTO(
                    comment.getNoteId(), comment.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM")),
                    comment.getContentUuid()));
            if (response == null || !response.isSuccess()) {
                throw new IllegalStateException("删除评论正文失败");
            }
        }
        if (commentMapper.deleteByPrimaryKey(commentId) != 1) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        }
        commentLikeMapper.deleteByCommentIds(List.of(commentId));

        boolean child = Objects.equals(comment.getLevel(), (byte) 1);
        String listKey = child
                ? RedisKeyConstants.buildChildCommentListKey(comment.getParentId())
                : RedisKeyConstants.buildCommentListKey(comment.getNoteId());
        CommentDTO event = CommentDTO.builder().noteId(comment.getNoteId()).commentId(commentId)
                .contentId(comment.getContentUuid()).yearMonth(comment.getCreateTime()
                        .format(DateTimeFormatter.ofPattern("yyyy-MM")))
                .parentCommentId(comment.getParentId()).level(comment.getLevel())
                .creatorId(comment.getUserId()).createTime(comment.getCreateTime()).build();
        Runnable postCommit = () -> {
            redisTemplate.executePipelined(new SessionCallback<>() {
                @Override
                @SuppressWarnings({"rawtypes", "unchecked"})
                public Object execute(RedisOperations operations) {
                    operations.opsForZSet().remove(listKey, Long.toString(commentId));
                    operations.delete(RedisKeyConstants.buildCommentDetailKey(commentId));
                    operations.delete(RedisKeyConstants.buildChildCommentDetailKey(commentId));
                    operations.delete(RedisKeyConstants.buildCountCommentKey(commentId));
                    if (child) {
                        operations.delete(RedisKeyConstants.buildCommentDetailKey(comment.getParentId()));
                        operations.delete(RedisKeyConstants.buildCountCommentKey(comment.getParentId()));
                        operations.delete(RedisKeyConstants.buildChildCommentListKey(comment.getParentId()));
                        LOCAL_COMMENT_CACHE.invalidate(comment.getParentId());
                    } else {
                        operations.delete(RedisKeyConstants.buildNoteCommentTotalKey(comment.getNoteId()));
                        LOCAL_COMMENT_CACHE.invalidate(commentId);
                    }
                    return null;
                }
            });

            SendMqRetryHelper mq = sendMqRetryHelperProvider.getIfAvailable();
            if (mq != null) {
                mq.send(MQConstants.TOPIC_DELETE_COMMENT_LOCAL_CACHE, MQConstants.TAG_DELETE_COMMENT, event);
                mq.send(MQConstants.TOPIC_DELETE_COMMENT, MQConstants.TAG_DELETE_COMMENT, event);
            }
        };
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            postCommit.run();
                        }
                    });
        } else {
            postCommit.run();
        }
    }

    @Override
    public void replyComment(ReplyCommentRequest request) {
        publishComment(new PublishCommentRequest(
                request.noteId(), request.content(), request.imageUrl(), request.replyCommentId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editComment(EditCommentReqVO request) {
        TComment comment = commentMapper.selectByPrimaryKey(request.commentId());
        if (comment == null) throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        if (!Objects.equals(UserContext.requireUserId(), comment.getUserId())) {
            throw new BizException(ResponseCodeEnum.COMMENT_CANT_OPERATE);
        }

        String content = request.content() == null ? null : request.content().strip();
        String imageUrl = request.imageUrl() == null ? null : request.imageUrl().strip();
        boolean contentEmpty = content == null || content.isEmpty();
        boolean imageEmpty = imageUrl == null || imageUrl.isEmpty();
        if (contentEmpty && imageEmpty) throw new BizException(ResponseCodeEnum.COMMENT_CONTENT_EMPTY);

        String yearMonth = comment.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        String contentId = null;
        if (!contentEmpty) {
            UUID contentUuid = comment.getContentUuid() == null || comment.getContentUuid().isBlank()
                    ? UUID.randomUUID() : UUID.fromString(comment.getContentUuid());
            contentId = contentUuid.toString();
            Response<Void> writeResponse = keyValueFeignApi.batchAddCommentContent(new BatchAddCommentContentReqDTO(
                    List.of(new AddCommentContentReqDTO(comment.getNoteId(), yearMonth, contentId, content))));
            if (writeResponse == null || !writeResponse.isSuccess()) {
                throw new IllegalStateException("更新评论正文失败");
            }
        } else if (comment.getContentUuid() != null && !comment.getContentUuid().isBlank()) {
            Response<Void> deleteResponse = keyValueFeignApi.deleteCommentContent(new DeleteCommentContentReqDTO(
                    comment.getNoteId(), yearMonth, comment.getContentUuid()));
            if (deleteResponse == null || !deleteResponse.isSuccess()) {
                throw new IllegalStateException("清除评论正文失败");
            }
        }

        if (commentMapper.updateCommentContentFields(comment.getId(), contentId, contentEmpty,
                imageEmpty ? null : imageUrl, LocalDateTime.now()) != 1) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        }
        invalidateCommentCachesAfterCommit(comment, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void topComment(TopCommentReqVO request) {
        long userId = UserContext.requireUserId();
        TComment comment = commentMapper.selectByPrimaryKey(request.commentId());
        if (comment == null) throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        if (!Objects.equals(comment.getLevel(), (byte) 0)) {
            throw new BizException(ResponseCodeEnum.COMMENT_CANT_OPERATE);
        }
        Response<Boolean> ownership = noteClient.isOwner(userId, comment.getNoteId());
        if (ownership == null || !ownership.isSuccess() || !Boolean.TRUE.equals(ownership.getData())) {
            throw new BizException(ResponseCodeEnum.COMMENT_CANT_OPERATE);
        }
        if (commentMapper.setTopLevelCommentStatus(comment.getNoteId(), comment.getId(), request.isTop()) < 1) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        }
        invalidateCommentCachesAfterCommit(comment, true);
    }

    @Override
    public void deleteCommentLocalCache(Long commentId) {
        LOCAL_COMMENT_CACHE.invalidate(commentId);
    }

    @Override
    public void publishComment(PublishCommentRequest request) {
        String content = request.content() == null ? null : request.content().strip();
        String imageUrl = request.imageUrl() == null ? null : request.imageUrl().strip();
        boolean contentEmpty = content == null || content.isEmpty();
        boolean imageEmpty = imageUrl == null || imageUrl.isEmpty();

        if (contentEmpty && imageEmpty) {
            throw new BizException(ResponseCodeEnum.COMMENT_CONTENT_EMPTY);
        }

        Long commentId = distributedIdGeneratorRpcService.nextCommentId();
        Long creatorId = UserContext.requireUserId();
        Response<Long> authorResponse = noteClient.findAuthorId(creatorId, request.noteId());
        if (authorResponse == null || !authorResponse.isSuccess() || authorResponse.getData() == null) {
            throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
        }
        LocalDateTime createTime = LocalDateTime.now();
        Long parentCommentId = 0L;
        Long replyUserId = null;
        Byte level = 0;
        if (request.replyCommentId() != null) {
            TComment repliedTo = commentMapper.selectByPrimaryKey(request.replyCommentId());
            if (repliedTo == null) {
                String pendingReference = redisTemplate.opsForValue().get("comment:pending:" + request.replyCommentId());
                if (pendingReference == null) {
                    throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
                }
                String[] fields = pendingReference.split("\\|", -1);
                if (fields.length != 4) {
                    throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
                }
                Long referencedParentId;
                Long referencedCreatorId;
                Long referencedNoteId;
                try {
                    referencedParentId = Long.valueOf(fields[0]);
                    referencedCreatorId = Long.valueOf(fields[1]);
                    level = Byte.valueOf(fields[2]);
                    referencedNoteId = Long.valueOf(fields[3]);
                } catch (NumberFormatException exception) {
                    throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
                }
                if (!Objects.equals(request.noteId(), referencedNoteId)) {
                    throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
                }
                parentCommentId = level == 0 ? request.replyCommentId() : referencedParentId;
                replyUserId = referencedCreatorId;
            } else {
                if (!Objects.equals(request.noteId(), repliedTo.getNoteId())) {
                    throw new BizException(ResponseCodeEnum.COMMENT_NOT_FOUND);
                }
                level = (byte) (repliedTo.getLevel() == null ? 0 : repliedTo.getLevel());
                parentCommentId = level == 0 ? repliedTo.getId() : repliedTo.getParentId();
                replyUserId = repliedTo.getUserId();
            }
        }

        CommentDTO publishCommentMqDTO = CommentDTO.builder()
                .noteId(request.noteId())
                .noteAuthorId(authorResponse.getData())
                .commentId(commentId)
                .contentId(UUID.randomUUID().toString())
                .contentEmpty(contentEmpty)
                .yearMonth(createTime.format(DateTimeFormatter.ofPattern("yyyy-MM")))
                .content(content)
                .imageUrl(imageEmpty ? null : imageUrl)
                .replyCommentId(request.replyCommentId())
                .parentCommentId(parentCommentId)
                .replyUserId(replyUserId)
                .level(request.replyCommentId() == null ? (byte) 0 : (byte) 1)
                .createTime(createTime)
                .creatorId(creatorId)
                .build();
        SendMqRetryHelper sendMqRetryHelper = sendMqRetryHelperProvider.getIfAvailable();
        if (sendMqRetryHelper == null) {
            throw new BizException(ResponseCodeEnum.COMMENT_PUBLISH_UNAVAILABLE);
        }
        String pendingParentId = parentCommentId.toString();
        redisTemplate.opsForValue().set("comment:pending:" + commentId,
                pendingParentId + "|" + creatorId + "|" + (request.replyCommentId() == null ? "0" : "1")
                        + "|" + request.noteId(),
                java.time.Duration.ofHours(12));
        sendMqRetryHelper.send(MQConstants.TOPIC_PUBLISH_COMMENT,
                MQConstants.TAG_PUBLISH_COMMENT, publishCommentMqDTO);
    }

    @Override
    public PageResponse<FindChildCommentItemRspVO> findChildCommentPageList(
            FindChildCommentPageListReqVO request, String authorization) {
        long pageSize = 6L;
        long pageNo = request.pageNo();
        Long parentId = request.parentCommentId();
        long total = readChildCommentTotal(parentId);
        if (total <= 0) return PageResponse.success(List.of(), pageNo, 0, pageSize);

        // 一级评论卡片已经展示第 1 条回复，分页列表从第 2 条开始。
        long offset = PageResponse.getOffset(pageNo, pageSize) + 1;
        String listKey = RedisKeyConstants.buildChildCommentListKey(parentId);
        if (Boolean.FALSE.equals(redisTemplate.hasKey(listKey))) {
            List<TComment> hotComments = commentMapper.selectChildPageList(parentId, 0, 500);
            if (hotComments != null && !hotComments.isEmpty()) {
                for (TComment comment : hotComments) {
                    // 回复列表按评论 ID 升序；同分成员由 Redis 按字符串顺序升序返回。
                    redisTemplate.opsForZSet().add(listKey, comment.getId().toString(), 0D);
                }
                redisTemplate.expire(listKey, ThreadLocalRandom.current().nextLong(1, 5 * 60 * 60 + 1),
                        TimeUnit.SECONDS);
            }
        }

        if (offset < 500 && Boolean.TRUE.equals(redisTemplate.hasKey(listKey))) {
            Set<String> ids = redisTemplate.opsForZSet().range(listKey, offset,
                    Math.min(offset + pageSize - 1, 499));
            if (ids != null && !ids.isEmpty()) {
                List<String> orderedIds = new ArrayList<>(ids);
                List<String> detailKeys = orderedIds.stream()
                        .map(id -> RedisKeyConstants.buildChildCommentDetailKey(Long.valueOf(id))).toList();
                List<String> cachedDetails = redisTemplate.opsForValue().multiGet(detailKeys);
                Map<Long, FindChildCommentItemRspVO> itemById = new LinkedHashMap<>();
                List<Long> missingIds = new ArrayList<>();
                for (int i = 0; i < orderedIds.size(); i++) {
                    Long commentId = Long.valueOf(orderedIds.get(i));
                    String cached = cachedDetails == null ? null : cachedDetails.get(i);
                    if (cached == null) {
                        missingIds.add(commentId);
                    } else {
                        try {
                            FindChildCommentItemRspVO item = JsonUtils.fromJsonString(cached,
                                    FindChildCommentItemRspVO.class);
                            itemById.put(item.commentId(), item);
                        } catch (IllegalArgumentException invalidEntry) {
                            missingIds.add(commentId);
                        }
                    }
                }
                if (!missingIds.isEmpty()) {
                    List<TComment> missingComments = commentMapper.selectChildByIds(parentId, missingIds);
                    List<FindChildCommentItemRspVO> rebuilt = buildChildCommentItems(missingComments, authorization);
                    rebuilt.forEach(item -> itemById.put(item.commentId(), item));
                    cacheChildCommentDetails(rebuilt);
                }
                List<FindChildCommentItemRspVO> page = orderedIds.stream().map(Long::valueOf)
                        .map(itemById::get).filter(Objects::nonNull).toList();
                return PageResponse.success(page, pageNo, total, pageSize);
            }
        }

        List<TComment> comments = commentMapper.selectChildPageList(parentId, offset, pageSize);
        List<FindChildCommentItemRspVO> items = buildChildCommentItems(comments, authorization);
        cacheChildCommentDetails(items);
        return PageResponse.success(items, pageNo, total, pageSize);
    }

    private List<FindChildCommentItemRspVO> buildChildCommentItems(
            List<TComment> comments, String authorization) {
        if (comments == null || comments.isEmpty()) return List.of();
        List<FindCommentContentReqDTO> contentRequests = new ArrayList<>();
        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        for (TComment comment : comments) {
            userIds.add(comment.getUserId());
            if (comment.getContentUuid() != null && !comment.getContentUuid().isBlank()) {
                contentRequests.add(new FindCommentContentReqDTO(
                        comment.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM")),
                        comment.getContentUuid()));
            }
            if (comment.getReplyCommentId() != null
                    && !Objects.equals(comment.getReplyCommentId(), comment.getParentId())
                    && comment.getReplyUserId() != null && comment.getReplyUserId() > 0) {
                userIds.add(comment.getReplyUserId());
            }
        }

        Map<String, String> contentById = Map.of();
        if (!contentRequests.isEmpty()) {
            Response<List<FindCommentContentRspDTO>> response = keyValueFeignApi.batchFindCommentContent(
                    new BatchFindCommentContentReqDTO(comments.get(0).getNoteId(), contentRequests));
            if (response != null && response.isSuccess() && response.getData() != null) {
                contentById = response.getData().stream().filter(Objects::nonNull)
                        .collect(Collectors.toMap(FindCommentContentRspDTO::contentId,
                                FindCommentContentRspDTO::content, (first, ignored) -> first));
            }
        }

        Map<Long, FindUserByIdRspDTO> userById = Map.of();
        if (!userIds.isEmpty()) {
            Response<List<FindUserByIdRspDTO>> response = userFeignApi.findByIds(
                    authorization, new FindUsersByIdsReqDTO(List.copyOf(userIds)));
            if (response != null && response.isSuccess() && response.getData() != null) {
                userById = response.getData().stream().filter(Objects::nonNull)
                        .collect(Collectors.toMap(FindUserByIdRspDTO::id, Function.identity(), (first, ignored) -> first));
            }
        }
        Map<String, String> finalContentById = contentById;
        Map<Long, FindUserByIdRspDTO> finalUserById = userById;
        List<FindChildCommentItemRspVO> items = new ArrayList<>(comments.size());
        for (TComment comment : comments) {
            FindUserByIdRspDTO author = finalUserById.get(comment.getUserId());
            Long replyUserId = null;
            String replyUserName = null;
            if (comment.getReplyCommentId() != null
                    && !Objects.equals(comment.getReplyCommentId(), comment.getParentId())) {
                FindUserByIdRspDTO replyUser = finalUserById.get(comment.getReplyUserId());
                if (replyUser != null) {
                    replyUserId = replyUser.id();
                    replyUserName = replyUser.nickName();
                }
            }
            String content = Boolean.TRUE.equals(comment.getIsContentEmpty())
                    ? null : finalContentById.get(comment.getContentUuid());
            items.add(new FindChildCommentItemRspVO(comment.getId(), comment.getUserId(),
                    author == null ? null : author.avatar(), author == null ? null : author.nickName(),
                    content, comment.getImageUrl(), formatRelativeTime(comment.getCreateTime()),
                    comment.getLikeTotal(), replyUserName, replyUserId));
        }
        return items;
    }

    private void cacheChildCommentDetails(List<FindChildCommentItemRspVO> items) {
        if (items == null || items.isEmpty()) return;
        for (FindChildCommentItemRspVO item : items) {
            redisTemplate.opsForValue().set(RedisKeyConstants.buildChildCommentDetailKey(item.commentId()),
                    JsonUtils.toJsonString(item), ThreadLocalRandom.current().nextLong(1, 5 * 60 * 60 + 1),
                    TimeUnit.SECONDS);
        }
    }

    @Override
    public PageResponse<FindCommentItemRspVO> findCommentPageList(FindCommentPageListReqVO request, String authorization) {
        long pageNo = request.pageNo();
        long pageSize = 10L;
        Long noteId = request.noteId();
        long total = readTopLevelCommentTotal(noteId);
        if (total <= 0) return PageResponse.success(List.of(), pageNo, 0, pageSize);

        long offset = PageResponse.getOffset(pageNo, pageSize);
        String listKey = RedisKeyConstants.buildCommentListKey(noteId);
        if (Boolean.FALSE.equals(redisTemplate.hasKey(listKey))) {
            List<TComment> hotComments = commentMapper.selectTopLevelPageList(noteId, 0, 500);
            if (hotComments != null && !hotComments.isEmpty()) {
                for (TComment comment : hotComments) {
                    double score = comment.getHeat() == null ? 0D : comment.getHeat().doubleValue();
                    if (Objects.equals(comment.getIsTop(), (byte) 1)) score += 1.0e15D;
                    redisTemplate.opsForZSet().add(listKey, comment.getId().toString(), score);
                }
                redisTemplate.expire(listKey, ThreadLocalRandom.current().nextLong(1, 5 * 60 * 60 + 1),
                        java.util.concurrent.TimeUnit.SECONDS);
            }
        }

        if (offset < 500 && Boolean.TRUE.equals(redisTemplate.hasKey(listKey))) {
            Set<String> ids = redisTemplate.opsForZSet().reverseRange(listKey, offset,
                    Math.min(offset + pageSize - 1, 499));
            if (ids != null && !ids.isEmpty()) {
                List<String> orderedIds = new ArrayList<>(ids);
                Map<Long, FindCommentItemRspVO> itemById = new LinkedHashMap<>();
                List<Long> missingIds = new ArrayList<>();
                for (String id : orderedIds) {
                    Long commentId = Long.valueOf(id);
                    FindCommentItemRspVO localItem = LOCAL_COMMENT_CACHE.getIfPresent(commentId);
                    if (localItem != null) itemById.put(commentId, localItem);
                    else missingIds.add(commentId);
                }
                List<String> detailKeys = missingIds.stream()
                        .map(RedisKeyConstants::buildCommentDetailKey).toList();
                List<String> cachedDetails = detailKeys.isEmpty() ? List.of()
                        : redisTemplate.opsForValue().multiGet(detailKeys);
                List<Long> databaseMisses = new ArrayList<>();
                for (int i = 0; i < missingIds.size(); i++) {
                    Long commentId = missingIds.get(i);
                    String cached = cachedDetails == null ? null : cachedDetails.get(i);
                    if (cached == null) {
                        databaseMisses.add(commentId);
                    } else {
                        try {
                            FindCommentItemRspVO item = JsonUtils.fromJsonString(cached, FindCommentItemRspVO.class);
                            itemById.put(item.commentId(), item);
                            LOCAL_COMMENT_CACHE.put(item.commentId(), item);
                        } catch (IllegalArgumentException invalidEntry) {
                            databaseMisses.add(commentId);
                        }
                    }
                }
                if (!databaseMisses.isEmpty()) {
                    List<TComment> missingComments = commentMapper.selectTopLevelByIds(databaseMisses);
                    List<FindCommentItemRspVO> rebuilt = buildTopLevelItems(noteId, missingComments, authorization);
                    rebuilt.forEach(item -> itemById.put(item.commentId(), item));
                    cacheCommentDetails(rebuilt);
                }
                List<FindCommentItemRspVO> page = orderedIds.stream().map(Long::valueOf)
                        .map(itemById::get).filter(Objects::nonNull).toList();
                return PageResponse.success(setCommentLikedData(setCommentCountData(page)), pageNo, total, pageSize);
            }
        }

        List<TComment> roots = commentMapper.selectTopLevelPageList(noteId, offset, pageSize);
        List<FindCommentItemRspVO> items = buildTopLevelItems(noteId, roots, authorization);
        cacheCommentDetails(items);
        return PageResponse.success(setCommentLikedData(setCommentCountData(items)), pageNo, total, pageSize);
    }

    /** 将当前用户的点赞关系附加到一级评论结果；点赞状态不写入共享评论缓存。 */
    private List<FindCommentItemRspVO> setCommentLikedData(List<FindCommentItemRspVO> items) {
        if (items == null || items.isEmpty()) return items == null ? List.of() : items;
        Long userId = UserContext.getUserId();
        if (userId == null) return items;

        ensureUserLikeStateLoaded(userId);
        String userLikeKey = RedisKeyConstants.buildUserCommentLikeKey(userId);
        return items.stream().map(item -> {
            boolean liked = item.commentId() != null
                    && redisTemplate.opsForZSet().score(userLikeKey, item.commentId().toString()) != null;
            return new FindCommentItemRspVO(item.commentId(), item.userId(), item.avatar(), item.nickname(),
                    item.content(), item.imageUrl(), item.createTime(), item.likeTotal(), item.childCommentTotal(),
                    item.firstReplyComment(), item.isTop(), liked);
        }).toList();
    }

    /** 从独立的评论计数 Hash 读取一级评论及首条回复的点赞数、子评论数。 */
    private List<FindCommentItemRspVO> setCommentCountData(List<FindCommentItemRspVO> items) {
        if (items == null || items.isEmpty()) return items == null ? List.of() : items;

        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        for (FindCommentItemRspVO item : items) {
            if (item.commentId() != null) ids.add(item.commentId());
            if (item.firstReplyComment() != null && item.firstReplyComment().commentId() != null) {
                ids.add(item.firstReplyComment().commentId());
            }
        }
        if (ids.isEmpty()) return items;

        List<Long> orderedIds = List.copyOf(ids);
        List<Object> hashes = redisTemplate.executePipelined(new SessionCallback<Object>() {
            @Override
            @SuppressWarnings({"rawtypes", "unchecked"})
            public Object execute(RedisOperations operations) {
                for (Long id : orderedIds) {
                    operations.opsForHash().entries(RedisKeyConstants.buildCountCommentKey(id));
                }
                return null;
            }
        });

        Map<Long, Map<Object, Object>> counts = new LinkedHashMap<>();
        List<Long> missingIds = new ArrayList<>();
        for (int i = 0; i < orderedIds.size(); i++) {
            Object result = hashes == null || i >= hashes.size() ? null : hashes.get(i);
            if (result instanceof Map<?, ?> map && !map.isEmpty()) {
                counts.put(orderedIds.get(i), (Map<Object, Object>) map);
            } else {
                missingIds.add(orderedIds.get(i));
            }
        }

        if (!missingIds.isEmpty()) {
            List<TComment> databaseCounts = commentMapper.selectCommentCountByIds(missingIds);
            if (databaseCounts != null) {
                for (TComment comment : databaseCounts) {
                    Map<Object, Object> values = new LinkedHashMap<>();
                    values.put(RedisKeyConstants.FIELD_LIKE_TOTAL, Objects.toString(comment.getLikeTotal(), "0"));
                    if (comment.getLevel() != null && comment.getLevel() == 0) {
                        values.put(RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL,
                                Objects.toString(comment.getReplyTotal(), "0"));
                    }
                    counts.put(comment.getId(), values);
                    String key = RedisKeyConstants.buildCountCommentKey(comment.getId());
                    Map<String, String> fields = new LinkedHashMap<>();
                    fields.put(RedisKeyConstants.FIELD_LIKE_TOTAL, Objects.toString(comment.getLikeTotal(), "0"));
                    if (comment.getLevel() != null && comment.getLevel() == 0) {
                        fields.put(RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL,
                                Objects.toString(comment.getReplyTotal(), "0"));
                    }
                    redisTemplate.opsForHash().putAll(key, fields);
                    redisTemplate.expire(key, ThreadLocalRandom.current().nextLong(1, 5 * 60 * 60 + 1),
                            TimeUnit.SECONDS);
                }
            }
        }

        return items.stream().map(item -> {
            Map<Object, Object> rootCount = counts.get(item.commentId());
            Long likes = countValue(rootCount, RedisKeyConstants.FIELD_LIKE_TOTAL, item.likeTotal());
            Long children = countValue(rootCount, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL,
                    item.childCommentTotal());
            FindChildCommentItemRspVO first = item.firstReplyComment();
            if (first != null) {
                Long firstLikes = countValue(counts.get(first.commentId()), RedisKeyConstants.FIELD_LIKE_TOTAL,
                        first.likeTotal());
                first = new FindChildCommentItemRspVO(first.commentId(), first.userId(), first.avatar(),
                        first.nickname(), first.content(), first.imageUrl(), first.createTime(), firstLikes,
                        first.replyUserName(), first.replyUserId());
            }
            return new FindCommentItemRspVO(item.commentId(), item.userId(), item.avatar(), item.nickname(),
                    item.content(), item.imageUrl(), item.createTime(), likes, children, first, item.isTop());
        }).toList();
    }

    private static Long countValue(Map<Object, Object> values, String field, Long fallback) {
        if (values == null) return fallback;
        Object value = values.get(field);
        return value == null ? fallback : Long.valueOf(value.toString());
    }

    private List<FindCommentItemRspVO> buildTopLevelItems(Long noteId, List<TComment> roots, String authorization) {
        if (roots == null || roots.isEmpty()) return List.of();
        List<Long> rootIds = roots.stream().map(TComment::getId).toList();
        List<TComment> firstReplies = commentMapper.selectFirstReplies(rootIds);
        Map<Long, TComment> firstByParent = firstReplies.stream()
                .collect(Collectors.toMap(TComment::getParentId, Function.identity(), (a, b) -> a));
        List<TComment> all = new ArrayList<>(roots);
        all.addAll(firstReplies);
        LinkedHashSet<Long> userIds = all.stream().map(TComment::getUserId).filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        all.stream().map(TComment::getReplyUserId).filter(id -> id != null && id > 0).forEach(userIds::add);
        List<FindCommentContentReqDTO> contentKeys = all.stream()
                .filter(c -> !Boolean.TRUE.equals(c.getIsContentEmpty()) && c.getContentUuid() != null)
                .map(c -> new FindCommentContentReqDTO(c.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM")), c.getContentUuid()))
                .distinct().toList();
        Map<String, String> contentById = Map.of();
        if (!contentKeys.isEmpty()) {
            Response<List<FindCommentContentRspDTO>> response = keyValueFeignApi.batchFindCommentContent(
                    new BatchFindCommentContentReqDTO(noteId, contentKeys));
            if (response != null && response.isSuccess() && response.getData() != null) {
                contentById = response.getData().stream().filter(Objects::nonNull).collect(Collectors.toMap(
                        FindCommentContentRspDTO::contentId, FindCommentContentRspDTO::content, (a, b) -> a));
            }
        }
        Map<Long, FindUserByIdRspDTO> userById = Map.of();
        if (!userIds.isEmpty()) {
            Response<List<FindUserByIdRspDTO>> response = userFeignApi.findByIds(
                    authorization, new FindUsersByIdsReqDTO(List.copyOf(userIds)));
            if (response != null && response.isSuccess() && response.getData() != null) {
                userById = response.getData().stream().filter(Objects::nonNull).collect(Collectors.toMap(
                        FindUserByIdRspDTO::id, Function.identity(), (a, b) -> a));
            }
        }
        Map<String, String> finalContentById = contentById;
        Map<Long, FindUserByIdRspDTO> finalUserById = userById;
        java.util.function.Function<TComment, FindCommentItemRspVO> convert = comment -> {
            FindUserByIdRspDTO user = finalUserById.get(comment.getUserId());
            String content = Boolean.TRUE.equals(comment.getIsContentEmpty()) ? null : finalContentById.get(comment.getContentUuid());
            return new FindCommentItemRspVO(comment.getId(), comment.getUserId(),
                    user == null ? null : user.avatar(), user == null ? null : user.nickName(), content,
                    comment.getImageUrl(), formatRelativeTime(comment.getCreateTime()), comment.getLikeTotal(),
                    comment.getReplyTotal(), null, Objects.equals(comment.getIsTop(), (byte) 1));
        };
        return roots.stream().map(root -> {
            FindCommentItemRspVO item = convert.apply(root);
            TComment reply = firstByParent.get(root.getId());
            if (reply == null) return item;
            FindUserByIdRspDTO replyAuthor = finalUserById.get(reply.getUserId());
            FindChildCommentItemRspVO firstReply = new FindChildCommentItemRspVO(reply.getId(), reply.getUserId(),
                    replyAuthor == null ? null : replyAuthor.avatar(),
                    replyAuthor == null ? null : replyAuthor.nickName(),
                    Boolean.TRUE.equals(reply.getIsContentEmpty()) ? null : finalContentById.get(reply.getContentUuid()),
                    reply.getImageUrl(), formatRelativeTime(reply.getCreateTime()), reply.getLikeTotal(), null, null);
            return new FindCommentItemRspVO(item.commentId(), item.userId(), item.avatar(), item.nickname(),
                    item.content(), item.imageUrl(), item.createTime(), item.likeTotal(), item.childCommentTotal(),
                    firstReply, item.isTop());
        }).toList();
    }

    private long readTopLevelCommentTotal(Long noteId) {
        String key = RedisKeyConstants.buildNoteCommentTotalKey(noteId);
        Object cached = redisTemplate.opsForHash().get(key, RedisKeyConstants.FIELD_COMMENT_TOTAL);
        if (cached != null) return Long.parseLong(cached.toString());
        Long total = commentMapper.selectTopLevelCommentTotal(noteId);
        if (total == null) return 0L;
        Boolean initialized = redisTemplate.opsForHash().putIfAbsent(
                key, RedisKeyConstants.FIELD_COMMENT_TOTAL, Long.toString(total));
        if (Boolean.TRUE.equals(initialized)) {
            redisTemplate.expire(key, ThreadLocalRandom.current().nextLong(60 * 60, 5 * 60 * 60 + 1),
                    java.util.concurrent.TimeUnit.SECONDS);
        }
        Object current = redisTemplate.opsForHash().get(key, RedisKeyConstants.FIELD_COMMENT_TOTAL);
        return current == null ? total : Long.parseLong(current.toString());
    }

    private void cacheCommentDetails(List<FindCommentItemRspVO> items) {
        if (items == null || items.isEmpty()) return;
        for (FindCommentItemRspVO item : items) {
            LOCAL_COMMENT_CACHE.put(item.commentId(), item);
            redisTemplate.opsForValue().set(RedisKeyConstants.buildCommentDetailKey(item.commentId()),
                    JsonUtils.toJsonString(item), ThreadLocalRandom.current().nextLong(1, 5 * 60 * 60 + 1),
                    java.util.concurrent.TimeUnit.SECONDS);
        }
    }

    /** Called after a comment-like batch commits so this process drops its stale comment card. */
    public static void invalidateLocalCommentCache(Long commentId) {
        if (commentId != null) LOCAL_COMMENT_CACHE.invalidate(commentId);
    }

    private void invalidateCommentCachesAfterCommit(TComment comment, boolean invalidateRootList) {
        boolean child = Objects.equals(comment.getLevel(), (byte) 1);
        Long rootId = child ? comment.getParentId() : comment.getId();
        CommentDTO event = CommentDTO.builder().commentId(comment.getId()).parentCommentId(comment.getParentId())
                .level(comment.getLevel()).noteId(comment.getNoteId()).build();
        Runnable invalidate = () -> {
            LOCAL_COMMENT_CACHE.invalidate(rootId);
            redisTemplate.delete(RedisKeyConstants.buildCommentDetailKey(rootId));
            if (child) redisTemplate.delete(RedisKeyConstants.buildChildCommentDetailKey(comment.getId()));
            if (invalidateRootList) redisTemplate.delete(RedisKeyConstants.buildCommentListKey(comment.getNoteId()));
            SendMqRetryHelper publisher = sendMqRetryHelperProvider.getIfAvailable();
            if (publisher != null) {
                publisher.send(MQConstants.TOPIC_DELETE_COMMENT_LOCAL_CACHE, MQConstants.TAG_DELETE_COMMENT, event);
            }
        };
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            invalidate.run();
                        }
                    });
        } else {
            invalidate.run();
        }
    }

    private void invalidateTopLevelCacheAfterCommit(Long changedCommentId) {
        TComment changedComment = commentMapper.selectByPrimaryKey(changedCommentId);
        if (changedComment == null) return;
        Long topLevelId = changedComment.getLevel() != null && changedComment.getLevel() == 1
                ? changedComment.getParentId() : changedComment.getId();
        Runnable invalidate = () -> {
            LOCAL_COMMENT_CACHE.invalidate(topLevelId);
            redisTemplate.delete(RedisKeyConstants.buildCommentDetailKey(topLevelId));
            if (changedComment.getLevel() != null && changedComment.getLevel() == 1) {
                redisTemplate.delete(RedisKeyConstants.buildChildCommentDetailKey(changedCommentId));
            }
            redisTemplate.delete(RedisKeyConstants.buildCountCommentKey(changedCommentId));
            if (changedComment.getLevel() == null || changedComment.getLevel() == 0) {
                redisTemplate.delete(RedisKeyConstants.buildCommentListKey(changedComment.getNoteId()));
            }
        };
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            invalidate.run();
                        }
                    });
        } else {
            invalidate.run();
        }
    }

    private long readChildCommentTotal(Long parentId) {
        String key = RedisKeyConstants.buildCountCommentKey(parentId);
        Object cached = redisTemplate.opsForHash().get(key, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL);
        if (cached != null) {
            return Long.parseLong(cached.toString());
        }

        Long total = commentMapper.selectChildCommentTotalById(parentId);
        if (total == null) {
            return 0L;
        }
        Boolean initialized = redisTemplate.opsForHash().putIfAbsent(
                key, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL, Long.toString(total));
        if (Boolean.TRUE.equals(initialized)) {
            redisTemplate.expire(key, ThreadLocalRandom.current().nextLong(1, 5 * 60 * 60 + 1),
                    java.util.concurrent.TimeUnit.SECONDS);
        }
        // Concurrently published replies may have created or incremented the Hash during the DB read.
        Object current = redisTemplate.opsForHash().get(key, RedisKeyConstants.FIELD_CHILD_COMMENT_TOTAL);
        return current == null ? total : Long.parseLong(current.toString());
    }

    private static String formatRelativeTime(LocalDateTime createTime) {
        Duration age = Duration.between(createTime, LocalDateTime.now());
        if (age.isNegative() || age.toMinutes() < 1) return "刚刚";
        if (age.toHours() < 1) return age.toMinutes() + "分钟前";
        if (age.toDays() < 1) return age.toHours() + "小时前";
        if (age.toDays() < 30) return age.toDays() + "天前";
        return createTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }
}
