package com.xiaohongshu.search.api;

import java.util.List;

/** Search results for the user index, ordered by follower count. */
public record UserSearchPage(List<Item> items, Pagination pagination) {
    public record Item(long id, String nickname, String avatar, String xiaohashuId,
            Integer noteTotal, Integer fansTotal, double score) {}
    public record Pagination(int page, int size, long total, int pages) {}
}
