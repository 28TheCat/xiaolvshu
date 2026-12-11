package com.xiaohongshu.note.api;

import java.util.List;

/** 通用游标分页结果；游标是本页最后一条记录的 ID。 */
public record NoteCursorPage<T>(List<T> items, Long nextCursor, boolean hasMore) {
    public NoteCursorPage {
        items = items == null ? List.of() : List.copyOf(items);
        if (!hasMore) nextCursor = null;
    }
}
