package com.xiaohongshu.comment.model.dataobject;

import jakarta.annotation.Generated;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TComment {
    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.id")
    private Long id;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.note_id")
    private Long noteId;
    private Long noteAuthorId;

    public Long getNoteAuthorId() { return noteAuthorId; }
    public void setNoteAuthorId(Long noteAuthorId) { this.noteAuthorId = noteAuthorId; }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.user_id")
    private Long userId;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.content_uuid")
    private String contentUuid;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.is_content_empty")
    private Boolean isContentEmpty;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.image_url")
    private String imageUrl;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.level")
    private Byte level;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_total")
    private Long replyTotal;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.like_total")
    private Long likeTotal;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.heat")
    private BigDecimal heat;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.parent_id")
    private Long parentId;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_comment_id")
    private Long replyCommentId;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_user_id")
    private Long replyUserId;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.is_top")
    private Byte isTop;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.create_time")
    private LocalDateTime createTime;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.update_time")
    private LocalDateTime updateTime;

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.id")
    public Long getId() {
        return id;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.id")
    public void setId(Long id) {
        this.id = id;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.note_id")
    public Long getNoteId() {
        return noteId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.note_id")
    public void setNoteId(Long noteId) {
        this.noteId = noteId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.user_id")
    public Long getUserId() {
        return userId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.user_id")
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.content_uuid")
    public String getContentUuid() {
        return contentUuid;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.content_uuid")
    public void setContentUuid(String contentUuid) {
        this.contentUuid = contentUuid == null ? null : contentUuid.trim();
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.is_content_empty")
    public Boolean getIsContentEmpty() {
        return isContentEmpty;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.is_content_empty")
    public void setIsContentEmpty(Boolean isContentEmpty) {
        this.isContentEmpty = isContentEmpty;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.image_url")
    public String getImageUrl() {
        return imageUrl;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.image_url")
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl == null ? null : imageUrl.trim();
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.level")
    public Byte getLevel() {
        return level;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.level")
    public void setLevel(Byte level) {
        this.level = level;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_total")
    public Long getReplyTotal() {
        return replyTotal;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_total")
    public void setReplyTotal(Long replyTotal) {
        this.replyTotal = replyTotal;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.like_total")
    public Long getLikeTotal() {
        return likeTotal;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.like_total")
    public void setLikeTotal(Long likeTotal) {
        this.likeTotal = likeTotal;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.heat")
    public BigDecimal getHeat() {
        return heat;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.heat")
    public void setHeat(BigDecimal heat) {
        this.heat = heat;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.parent_id")
    public Long getParentId() {
        return parentId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.parent_id")
    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_comment_id")
    public Long getReplyCommentId() {
        return replyCommentId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_comment_id")
    public void setReplyCommentId(Long replyCommentId) {
        this.replyCommentId = replyCommentId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_user_id")
    public Long getReplyUserId() {
        return replyUserId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.reply_user_id")
    public void setReplyUserId(Long replyUserId) {
        this.replyUserId = replyUserId;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.is_top")
    public Byte getIsTop() {
        return isTop;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.is_top")
    public void setIsTop(Byte isTop) {
        this.isTop = isTop;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.create_time")
    public LocalDateTime getCreateTime() {
        return createTime;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.create_time")
    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.update_time")
    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source field: t_comment.update_time")
    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
