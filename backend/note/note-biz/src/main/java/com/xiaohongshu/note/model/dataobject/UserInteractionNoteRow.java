package com.xiaohongshu.note.model.dataobject;

import java.time.LocalDateTime;

/** Note card fields selected from a user's like or collection relation. */
public class UserInteractionNoteRow {
    private Long noteId;
    private Integer type;
    private String cover;
    private String videoUri;
    private String title;
    private Long creatorId;
    private Long likeTotal;
    private Long collectTotal;
    private Long commentTotal;
    private Boolean isTop;
    private Integer visible;
    private Integer status;
    private LocalDateTime createTime;

    public Long getNoteId() { return noteId; }
    public void setNoteId(Long noteId) { this.noteId = noteId; }
    public Integer getType() { return type; }
    public void setType(Integer type) { this.type = type; }
    public String getCover() { return cover; }
    public void setCover(String cover) { this.cover = cover; }
    public String getVideoUri() { return videoUri; }
    public void setVideoUri(String videoUri) { this.videoUri = videoUri; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
    public Long getLikeTotal() { return likeTotal; }
    public void setLikeTotal(Long likeTotal) { this.likeTotal = likeTotal; }
    public Long getCollectTotal() { return collectTotal; }
    public void setCollectTotal(Long collectTotal) { this.collectTotal = collectTotal; }
    public Long getCommentTotal() { return commentTotal; }
    public void setCommentTotal(Long commentTotal) { this.commentTotal = commentTotal; }
    public Boolean getIsTop() { return isTop; }
    public void setIsTop(Boolean isTop) { this.isTop = isTop; }
    public Integer getVisible() { return visible; }
    public void setVisible(Integer visible) { this.visible = visible; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
