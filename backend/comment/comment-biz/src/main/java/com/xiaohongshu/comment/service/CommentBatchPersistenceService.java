package com.xiaohongshu.comment.service;

import com.xiaohongshu.comment.constant.RedisKeyConstants;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.model.dataobject.TComment;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.beans.factory.annotation.Autowired;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;

/** 将 RocketMQ 评论事件按批次幂等写入 MySQL。 */
@Service
public class CommentBatchPersistenceService {

    private static final Logger log = LoggerFactory.getLogger(CommentBatchPersistenceService.class);

    private final TCommentMapper commentMapper;
    private final StringRedisTemplate redis;
    @Autowired private NotificationOutboxWriter notificationOutbox;

    public CommentBatchPersistenceService(TCommentMapper commentMapper, StringRedisTemplate redis) {
        this.commentMapper = commentMapper;
        this.redis = redis;
    }

    @Transactional
    public int persist(List<TComment> comments) {
        if (comments == null || comments.isEmpty()) return 0;
        List<Long> ids = comments.stream().map(TComment::getId).filter(Objects::nonNull).distinct().toList();
        Set<Long> persistedIds = ids.isEmpty() ? Set.of() : commentMapper.selectByCommentIds(ids).stream()
                .map(TComment::getId).collect(Collectors.toSet());

        List<TComment> newComments = comments.stream()
                .filter(comment -> comment.getId() != null && !persistedIds.contains(comment.getId()))
                .toList();
        if (newComments.isEmpty()) return 0;

        int inserted = commentMapper.batchInsertPublishedComments(newComments);
        for (TComment comment : newComments) {
            if (Objects.equals(comment.getLevel(), (byte) 0)) {
                Long recipient = comment.getNoteId() == null ? null : notificationOutbox.noteAuthor(comment.getNoteId());
                if (recipient != null) notificationOutbox.append("comment", comment.getId().toString(), recipient,
                        comment.getUserId(), 1, "有人评论了你的笔记", java.util.Map.of("noteId", comment.getNoteId(), "commentId", comment.getId()));
            } else if (comment.getReplyUserId() != null) {
                notificationOutbox.append("comment", comment.getId().toString(), comment.getReplyUserId(),
                        comment.getUserId(), 5, "有人回复了你的评论", java.util.Map.of("noteId", comment.getNoteId(), "commentId", comment.getId(), "parentId", comment.getParentId()));
            }
        }
        List<Long> repliedParentIds = newComments.stream()
                .filter(comment -> Objects.equals(comment.getLevel(), (byte) 1))
                .map(TComment::getParentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        for (Long parentId : repliedParentIds) {
            int replyCount = (int) newComments.stream()
                    .filter(comment -> Objects.equals(comment.getLevel(), (byte) 1)
                            && Objects.equals(comment.getParentId(), parentId))
                    .count();
            if (commentMapper.incrementChildCommentTotalByCount(parentId, replyCount) != 1) {
                // Parent event may still be in flight; roll back this batch and let MQ retry.
                throw new IllegalStateException("一级评论尚未落库，稍后重试子评论批次: " + parentId);
            }
        }
        List<TComment> topLevelComments = newComments.stream()
                .filter(comment -> Objects.equals(comment.getLevel(), (byte) 0)).toList();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    topLevelComments.stream().map(TComment::getNoteId).distinct().forEach(noteId -> {
                                String totalKey = RedisKeyConstants.buildNoteCommentTotalKey(noteId);
                                redis.delete(totalKey);
                                redis.delete(RedisKeyConstants.buildCommentListKey(noteId));
                            });
                    repliedParentIds.forEach(parentId -> {
                        String countKey = RedisKeyConstants.buildCountCommentKey(parentId);
                        redis.delete(countKey);
                        redis.delete(RedisKeyConstants.buildChildCommentListKey(parentId));
                        redis.delete(RedisKeyConstants.buildCommentDetailKey(parentId));
                    });
                }
            });
        }
        log.info("评论批量写库完成, eventCount: {}, insertedCount: {}", comments.size(), inserted);
        return inserted;
    }
}
