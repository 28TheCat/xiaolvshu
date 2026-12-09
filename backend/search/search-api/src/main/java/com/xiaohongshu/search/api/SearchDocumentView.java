package com.xiaohongshu.search.api;

import java.time.Instant;
import java.util.List;

/** Public search result document fields. */
public record SearchDocumentView(
        String id,
        String type,
        String title,
        String content,
        List<String> tags,
        String ownerId,
        Instant publishedAt,
        double score) {
}
