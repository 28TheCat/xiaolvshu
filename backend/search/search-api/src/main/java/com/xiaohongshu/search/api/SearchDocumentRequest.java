package com.xiaohongshu.search.api;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Domain data sent by a producer to add or update a searchable document. */
public record SearchDocumentRequest(
        @NotBlank String type,
        @NotBlank String title,
        String content,
        List<String> tags,
        String ownerId,
        @NotNull Instant publishedAt) {
}
