package com.xiaohongshu.note.feed;

import java.util.List;

public record FollowingFeedPage(List<FeedNoteView> posts, Pagination pagination) {
    public record Pagination(int page, int limit, long total, long pages) { }
}
