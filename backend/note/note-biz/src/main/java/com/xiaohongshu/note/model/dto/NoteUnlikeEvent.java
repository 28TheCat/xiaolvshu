package com.xiaohongshu.note.model.dto;

import java.util.UUID;

/** 一次成功的笔记点赞状态变更。 */
public record NoteUnlikeEvent(UUID eventId, long userId, long noteId, Action action, long occurredAt, long sequence) {
    public enum Action { LIKE, UNLIKE, COLLECT, UNCOLLECT }

    /** Compatibility constructor; Redis Lua assigns the monotonic sequence before publishing. */
    public NoteUnlikeEvent(UUID eventId, long userId, long noteId, Action action, long occurredAt) {
        this(eventId, userId, noteId, action, occurredAt, 0L);
    }

    public NoteUnlikeEvent {
        if (eventId == null || userId <= 0 || noteId <= 0 || action == null || occurredAt <= 0 || sequence < 0) {
            throw new IllegalArgumentException("点赞事件字段无效");
        }
    }

    /** Legacy events use their wall-clock time until all queued messages carry a Lua sequence. */
    public long orderingVersion() {
        return sequence > 0 ? sequence : occurredAt;
    }
}
