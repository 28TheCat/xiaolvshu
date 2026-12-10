package com.xiaohongshu.search.api;

import java.time.LocalDateTime;
import java.util.List;

/** Search results for the note index. */
public record NoteSearchPage(List<Item> items, Pagination pagination) {
    public record Item(long id, String cover, String title, String topic, String creatorNickname,
            String creatorAvatar, Integer type, LocalDateTime createTime, LocalDateTime updateTime,
            Integer likeTotal, Integer collectTotal, Integer commentTotal, double score) {}
    public record Pagination(int page, int size, long total, int pages) {}
}
