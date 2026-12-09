package com.xiaohongshu.search.api;

import java.util.List;

/** Search results and offset pagination metadata. */
public record SearchPage(List<SearchDocumentView> items, Pagination pagination) {
    public record Pagination(int page, int size, long total, int pages) {
    }
}
