package com.xiaohongshu.note.api;

import java.time.LocalDateTime;

/** 小红书笔记流和个人主页共用的卡片数据。 */
public record NoteCardDTO(
        Long noteId,
        Integer type,
        String cover,
        String videoUri,
        String title,
        Long creatorId,
        String nickname,
        String avatar,
        String likeTotal,
        Boolean isTop,
        Integer visible,
        Integer status,
        LocalDateTime createTime) {}
