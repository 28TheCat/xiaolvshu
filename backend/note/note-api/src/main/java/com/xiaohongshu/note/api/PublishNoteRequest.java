package com.xiaohongshu.note.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;

/** 发布页提交的笔记内容、媒体信息及分类数据。 */
public record PublishNoteRequest(
        @NotBlank(message = "笔记标题不能为空") @Size(max = 100, message = "标题不能超过100个字符") String title,
        @Size(max = 2000, message = "正文不能超过2000个字符") String content,
        List<JsonNode> images,
        JsonNode video,
        Map<String, String> imageDescriptions,
        @Size(max = 10, message = "标签最多10个") List<@NotBlank(message = "标签不能为空") String> tags,
        @JsonAlias("category_id") @NotNull(message = "请选择分类") Long categoryId,
        @NotNull(message = "笔记类型不能为空") Integer type,
        @Size(max = 50) List<@Positive Long> mentionUserIds) {

    /** Source-compatible constructor for callers that do not provide mentions. */
    public PublishNoteRequest(String title, String content, List<JsonNode> images, JsonNode video,
            Map<String, String> imageDescriptions, List<String> tags, Long categoryId, Integer type) {
        this(title, content, images, video, imageDescriptions, tags, categoryId, type, List.of());
    }
}
