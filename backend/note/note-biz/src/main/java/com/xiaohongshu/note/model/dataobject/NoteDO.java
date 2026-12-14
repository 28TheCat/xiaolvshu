package com.xiaohongshu.note.model.dataobject;

import java.time.LocalDateTime;

/** 笔记元数据持久化对象，对应数据库中的笔记记录。 */
public class NoteDO {
    /** 笔记主键。 */
    private Long id;

    /** 笔记标题。 */
    private String title;

    /** 正文是否为空。 */
    private Boolean isContentEmpty;

    /** 笔记创建者用户 ID。 */
    private Long creatorId;

    /** 关联话题 ID。 */
    private Long topicId;

    /** 关联话题名称快照。 */
    private String topicName;

    /** 是否置顶。 */
    private Boolean isTop;

    /** 笔记类型的持久化编码。 */
    private Integer type;

    /** 以逗号分隔的图片地址。 */
    private String imgUris;

    /** 视频地址。 */
    private String videoUri;

    /** 笔记可见性编码。 */
    private Integer visible;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 最近更新时间。 */
    private LocalDateTime updateTime;

    /** 笔记审核或展示状态编码。 */
    private Integer status;

    /** 正文存储记录的 UUID，用于关联独立正文存储。 */
    private String contentUuid;
    private String contentVersionUuid;

    public String getContentVersionUuid() { return contentVersionUuid; }
    public void setContentVersionUuid(String value) { contentVersionUuid = value; }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? null : title.trim();
    }

    public Boolean getIsContentEmpty() {
        return isContentEmpty;
    }

    public void setIsContentEmpty(Boolean isContentEmpty) {
        this.isContentEmpty = isContentEmpty;
    }

    public Long getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(Long creatorId) {
        this.creatorId = creatorId;
    }

    public Long getTopicId() {
        return topicId;
    }

    public void setTopicId(Long topicId) {
        this.topicId = topicId;
    }

    public String getTopicName() {
        return topicName;
    }

    public void setTopicName(String topicName) {
        this.topicName = topicName == null ? null : topicName.trim();
    }

    public Boolean getIsTop() {
        return isTop;
    }

    public void setIsTop(Boolean isTop) {
        this.isTop = isTop;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }

    public String getImgUris() {
        return imgUris;
    }

    public void setImgUris(String imgUris) {
        this.imgUris = imgUris == null ? null : imgUris.trim();
    }

    public String getVideoUri() {
        return videoUri;
    }

    public void setVideoUri(String videoUri) {
        this.videoUri = videoUri == null ? null : videoUri.trim();
    }

    public Integer getVisible() {
        return visible;
    }

    public void setVisible(Integer visible) {
        this.visible = visible;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getContentUuid() {
        return contentUuid;
    }

    public void setContentUuid(String contentUuid) {
        this.contentUuid = contentUuid == null ? null : contentUuid.trim();
    }
}
