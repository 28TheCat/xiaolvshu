package com.xiaohongshu.search.domain;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.Setting;

/** Document stored in the dedicated note index. */
@Document(indexName = "note", createIndex = true)
@Setting(shards = 1, replicas = 1)
public class NoteSearchDocument {
    @Id
    private String documentId;
    @Field(type = FieldType.Long)
    private Long id;
    @Field(type = FieldType.Keyword)
    private String cover;
    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String title;
    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String topic;
    @Field(name = "creator_nickname", type = FieldType.Keyword)
    private String creatorNickname;
    @Field(name = "creator_avatar", type = FieldType.Keyword)
    private String creatorAvatar;
    /** Internal relation used to keep user note_total in sync with indexed public notes. */
    @Field(name = "creator_id", type = FieldType.Long)
    private Long creatorId;
    @Field(type = FieldType.Integer)
    private Integer type;
    @Field(name = "create_time", type = FieldType.Date, format = DateFormat.custom, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;
    @Field(name = "update_time", type = FieldType.Date, format = DateFormat.custom, pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
    @Field(name = "like_total", type = FieldType.Integer)
    private Integer likeTotal;
    @Field(name = "collect_total", type = FieldType.Integer)
    private Integer collectTotal;
    @Field(name = "comment_total", type = FieldType.Integer)
    private Integer commentTotal;

    public NoteSearchDocument() {}

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCover() { return cover; }
    public void setCover(String cover) { this.cover = cover; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getCreatorNickname() { return creatorNickname; }
    public void setCreatorNickname(String creatorNickname) { this.creatorNickname = creatorNickname; }
    public String getCreatorAvatar() { return creatorAvatar; }
    public void setCreatorAvatar(String creatorAvatar) { this.creatorAvatar = creatorAvatar; }
    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
    public Integer getType() { return type; }
    public void setType(Integer type) { this.type = type; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
    public Integer getLikeTotal() { return likeTotal; }
    public void setLikeTotal(Integer likeTotal) { this.likeTotal = likeTotal; }
    public Integer getCollectTotal() { return collectTotal; }
    public void setCollectTotal(Integer collectTotal) { this.collectTotal = collectTotal; }
    public Integer getCommentTotal() { return commentTotal; }
    public void setCommentTotal(Integer commentTotal) { this.commentTotal = commentTotal; }
}
