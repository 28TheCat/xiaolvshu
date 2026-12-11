package com.xiaohongshu.comment.model.dto;

import java.util.UUID;

/** 评论点赞关系的绝对状态事件；重复投递可安全重放。 */
public record CommentLikeEvent(UUID eventId, long userId, long commentId, Action action, long occurredAt,
                               long sequence) {
    public enum Action { LIKE, UNLIKE }

    public CommentLikeEvent {
        if (eventId == null || userId <= 0 || commentId <= 0 || action == null || occurredAt <= 0 || sequence < 0) {
            throw new IllegalArgumentException("评论点赞事件字段无效");
        }
    }

    public CommentLikeEvent(UUID eventId, long userId, long commentId, Action action, long occurredAt) {
        this(eventId, userId, commentId, action, occurredAt, 0);
    }

    public CommentLikeEvent withSequence(long outboxSequence) {
        return new CommentLikeEvent(eventId, userId, commentId, action, occurredAt, outboxSequence);
    }
}
