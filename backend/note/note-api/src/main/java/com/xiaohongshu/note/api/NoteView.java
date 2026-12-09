package com.xiaohongshu.note.api;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 笔记详情响应，正文及发布元数据由内容服务和笔记服务组合提供。 */
public record NoteView(UUID noteId, String content, String title, List<JsonNode> images, JsonNode video,
        Map<String, String> imageDescriptions, List<String> tags, Long categoryId, Integer type, Integer status) {
    /** 创建仅包含正文的兼容响应。 */
    public NoteView(UUID noteId, String content) {
        this(noteId, content, null, null, null, null, null, null, null, null);
    }
}
