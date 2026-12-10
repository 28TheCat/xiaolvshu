package com.xiaohongshu.note.model.dto;

import java.util.UUID;

/** 一次成功的笔记点赞状态变更。 */
public record NoteUnlikeEvent(UUID eventId, long userId, long noteId, Action action, long occurredAt) {
    public enum Action { LIKE, UNLIKE }

    public NoteUnlikeEvent {
        if (eventId == null || userId <= 0 || noteId <= 0 || action == null || occurredAt <= 0) {
            throw new IllegalArgumentException("点赞事件字段无效");
        }
    }
}
