package com.xiaohongshu.note.feed;

import java.time.LocalDateTime;
import java.util.List;

/** 推荐流笔记卡片元数据。 */
public record FeedNoteView(
        Long noteId,
        String title,
        Long creatorId,
        Integer type,
        List<String> images,
        String cover,
        String coverThumbnail,
        String videoUri,
        String topicName,
        LocalDateTime createTime,
        String nickname,
        String avatar,
        Long likeTotal,
        Long collectTotal,
        Long commentTotal,
        Boolean liked,
        Boolean collected,
        Boolean isTop,
        Integer visible,
        Integer status) { }
