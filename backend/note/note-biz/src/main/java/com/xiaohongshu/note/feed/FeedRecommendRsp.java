package com.xiaohongshu.note.feed;

import java.util.List;

/** 推荐流分页响应；seed 和不透明游标用于延续同一轮结果。 */
public record FeedRecommendRsp(
        List<FeedNoteView> posts,
        String seed,
        String nextCursor,
        boolean hasMore) { }
