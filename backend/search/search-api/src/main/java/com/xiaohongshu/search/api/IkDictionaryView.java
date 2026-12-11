package com.xiaohongshu.search.api;

import java.time.Instant;
import java.util.List;

/** Current custom IK dictionary and its modification metadata. */
public record IkDictionaryView(List<String> words, int size, String etag, Instant updatedAt) {
}
