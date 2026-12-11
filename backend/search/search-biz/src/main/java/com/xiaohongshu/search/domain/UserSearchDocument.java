package com.xiaohongshu.search.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.Setting;

/** Document stored in the dedicated user index. */
@Document(indexName = "user", createIndex = true)
@Setting(shards = 1, replicas = 1)
public class UserSearchDocument {
    @Id
    private String documentId;
    @Field(name = "id", type = FieldType.Long)
    private Long userId;
    @Field(type = FieldType.Text, analyzer = "ik_max_word", searchAnalyzer = "ik_smart")
    private String nickname;
    @Field(type = FieldType.Keyword)
    private String avatar;
    @Field(name = "xiaohashu_id", type = FieldType.Keyword)
    private String xiaohashuId;
    @Field(name = "note_total", type = FieldType.Integer)
    private Integer noteTotal;
    @Field(name = "fans_total", type = FieldType.Integer)
    private Integer fansTotal;

    public UserSearchDocument() {}

    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getXiaohashuId() { return xiaohashuId; }
    public void setXiaohashuId(String xiaohashuId) { this.xiaohashuId = xiaohashuId; }
    public Integer getNoteTotal() { return noteTotal; }
    public void setNoteTotal(Integer noteTotal) { this.noteTotal = noteTotal; }
    public Integer getFansTotal() { return fansTotal; }
    public void setFansTotal(Integer fansTotal) { this.fansTotal = fansTotal; }
}
