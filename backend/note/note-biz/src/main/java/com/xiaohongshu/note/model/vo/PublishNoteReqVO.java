package com.xiaohongshu.note.model.vo;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import java.util.List;
import java.util.Map;

/** 笔记发布接口的 HTTP 请求参数及基础校验规则。 */
public class PublishNoteReqVO {
    @NotBlank(message = "笔记标题不能为空")
    @Size(max = 100, message = "标题不能超过100个字符")
    private String title;

    @NotBlank(message = "笔记正文不能为空")
    @Size(max = 2000, message = "正文不能超过2000个字符")
    private String content;

    private List<JsonNode> images;
    private JsonNode video;
    private Map<String, String> imageDescriptions;

    @Size(max = 10, message = "标签最多10个")
    private List<@NotBlank(message = "标签不能为空") String> tags;

    @Size(max = 50)
    private List<@Positive Long> mentionUserIds;

    @JsonAlias("category_id")
    @NotNull(message = "请选择分类")
    private Long categoryId;

    @NotNull(message = "笔记类型不能为空")
    private Integer type;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? null : title.strip();
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<JsonNode> getImages() {
        return images;
    }

    public void setImages(List<JsonNode> images) {
        this.images = images;
    }

    public JsonNode getVideo() {
        return video;
    }

    public void setVideo(JsonNode video) {
        this.video = video;
    }

    public Map<String, String> getImageDescriptions() {
        return imageDescriptions;
    }

    public void setImageDescriptions(Map<String, String> imageDescriptions) {
        this.imageDescriptions = imageDescriptions;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public List<Long> getMentionUserIds() { return mentionUserIds; }

    public void setMentionUserIds(List<Long> mentionUserIds) { this.mentionUserIds = mentionUserIds; }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }
}
