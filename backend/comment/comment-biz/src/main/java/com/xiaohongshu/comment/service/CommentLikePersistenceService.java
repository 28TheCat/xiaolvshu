package com.xiaohongshu.comment.service;

import com.xiaohongshu.comment.mapper.TCommentLikeMapper;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.model.dto.CommentLikeEvent;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import com.xiaohongshu.comment.model.dataobject.TComment;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.retry.SendMqRetryHelper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.beans.factory.ObjectProvider;
import com.xiaohongshu.comment.constant.RedisKeyConstants;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;
import org.springframework.beans.factory.annotation.Autowired;

/** 合并同一批中的重复操作，再批量持久化评论点赞关系。 */
@Service
public class CommentLikePersistenceService {
    private final TCommentLikeMapper likes;
    private final TCommentMapper comments;
    private final StringRedisTemplate redis;
    private final ObjectProvider<SendMqRetryHelper> cacheInvalidationPublisher;
    @Autowired private NotificationOutboxWriter notificationOutbox;

    public CommentLikePersistenceService(TCommentLikeMapper likes, TCommentMapper comments,
            StringRedisTemplate redis, ObjectProvider<SendMqRetryHelper> cacheInvalidationPublisher) {
        this.likes = likes;
        this.comments = comments;
        this.redis = redis;
        this.cacheInvalidationPublisher = cacheInvalidationPublisher;
    }

    @Transactional(rollbackFor = Exception.class)
    public void applyBatch(List<CommentLikeEvent> batch) {
        if (batch == null || batch.isEmpty()) return;
        Map<UserCommentKey, CommentLikeEvent> lastByPair = new LinkedHashMap<>();
        for (CommentLikeEvent event : batch) {
            lastByPair.merge(new UserCommentKey(event.userId(), event.commentId()), event,
                    (previous, next) -> next.sequence() >= previous.sequence() ? next : previous);
        }
        List<CommentLikeEvent> merged = new ArrayList<>(lastByPair.values());
        List<Long> commentIds = merged.stream().map(CommentLikeEvent::commentId).distinct().sorted().toList();
        if (!commentIds.isEmpty()) {
            Set<Long> existingIds = Set.copyOf(comments.selectIdsForUpdate(commentIds));
            if (existingIds.isEmpty()) return;
            List<CommentLikeEvent> valid = merged.stream()
                    .filter(event -> existingIds.contains(event.commentId()))
                    .filter(this::isNewerThanStored)
                    .toList();
            if (valid.isEmpty()) return;
            List<CommentLikeEvent> validLikes = valid.stream()
                    .filter(event -> event.action() == CommentLikeEvent.Action.LIKE).toList();
            List<CommentLikeEvent> validUnlikes = valid.stream()
                    .filter(event -> event.action() == CommentLikeEvent.Action.UNLIKE)
                    .toList();
            Set<UserCommentKey> alreadyLiked = new java.util.HashSet<>();
            validLikes.stream().filter(e -> likes.existsByUserIdAndCommentId(e.userId(), e.commentId()))
                    .forEach(e -> alreadyLiked.add(new UserCommentKey(e.userId(), e.commentId())));
            // Apply after locking the affected comments so concurrently processed batches cannot lose count updates.
            if (!validLikes.isEmpty()) likes.insertLikes(validLikes);
            for (CommentLikeEvent event : validLikes) {
                if (alreadyLiked.contains(new UserCommentKey(event.userId(), event.commentId()))) continue;
                Long recipient = notificationOutbox == null ? null : notificationOutbox.commentAuthor(event.commentId());
                if (recipient != null) notificationOutbox.append("comment-like", event.eventId().toString(), recipient,
                        event.userId(), 2, "有人赞了你的评论", Map.of("commentId", event.commentId(), "sequence", event.sequence()));
            }
            if (!validUnlikes.isEmpty()) likes.deleteLikes(validUnlikes);
            List<CommentLikeEvent> versioned = valid.stream().filter(event -> event.sequence() > 0).toList();
            if (!versioned.isEmpty()) likes.saveLastSequences(versioned);
            List<Long> changedIds = valid.stream().map(CommentLikeEvent::commentId).distinct().sorted().toList();
            likes.refreshLikeCounts(changedIds);
            List<TComment> changedComments = comments.selectByCommentIds(changedIds);
            Runnable invalidateCaches = () -> {
                for (TComment comment : changedComments) {
                    Long topLevelId = comment.getLevel() != null && comment.getLevel() == 1
                            ? comment.getParentId() : comment.getId();
                    if (topLevelId != null) redis.delete(RedisKeyConstants.buildCommentDetailKey(topLevelId));
                    redis.delete(RedisKeyConstants.buildCountCommentKey(comment.getId()));
                    if (comment.getLevel() != null && comment.getLevel() == 1) {
                        redis.delete(RedisKeyConstants.buildChildCommentDetailKey(comment.getId()));
                    } else if (comment.getNoteId() != null) {
                        redis.delete(RedisKeyConstants.buildCommentListKey(comment.getNoteId()));
                    }
                    SendMqRetryHelper publisher = cacheInvalidationPublisher.getIfAvailable();
                    if (publisher != null && topLevelId != null) {
                        CommentDTO cacheEvent = CommentDTO.builder().commentId(topLevelId).level((byte) 0).build();
                        publisher.send(MQConstants.TOPIC_DELETE_COMMENT_LOCAL_CACHE,
                                MQConstants.TAG_DELETE_COMMENT, cacheEvent);
                    }
                }
            };
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCommit() { invalidateCaches.run(); }
                });
            } else {
                invalidateCaches.run();
            }
        }
    }

    private boolean isNewerThanStored(CommentLikeEvent event) {
        // A missing watermark permits legacy messages. Once a sequenced event applies, sequence zero is stale.
        Long lastSequence = likes.selectLastSequenceForUpdate(event.userId(), event.commentId());
        return lastSequence == null || event.sequence() > lastSequence;
    }

    private record UserCommentKey(long userId, long commentId) { }
}
