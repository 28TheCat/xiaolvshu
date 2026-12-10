package com.xiaohongshu.note.api;

import java.util.List;

/** 笔记游标分页结果。 */
public record NoteCursorPage(List<NoteSummaryView> items, Long nextCursor, boolean hasMore) {}
