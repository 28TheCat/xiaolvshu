package com.xiaohongshu.note.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 笔记发布成功后的响应，包含笔记标识、内容、媒体及发布状态。 */
public record PublishedNoteView(UUID noteId, String title, String content, List<JsonNode> images,
        JsonNode video, Map<String, String> imageDescriptions, List<String> tags, Long categoryId,
        Integer type, Integer status) {
}
