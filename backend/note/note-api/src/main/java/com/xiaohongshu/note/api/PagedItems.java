package com.xiaohongshu.note.api;

import java.util.List;

/** Page-number pagination envelope for user interaction lists. */
public record PagedItems<T>(List<T> items, int page, int limit, long total, int pages) {
    public PagedItems {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
