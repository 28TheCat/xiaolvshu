package com.xiaohongshu.note.api;

import java.time.LocalDateTime;

/** 当前用户笔记列表中的卡片摘要。 */
public record NoteSummaryView(
        Long id,
        String title,
        String imgUris,
        String videoUri,
        Integer type,
        Boolean isTop,
        Integer visible,
        Integer status,
        LocalDateTime createTime) {}
