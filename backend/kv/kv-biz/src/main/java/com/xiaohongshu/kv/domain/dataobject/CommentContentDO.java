package com.xiaohongshu.kv.domain.dataobject;

import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

/** Cassandra record for comment text. */
@Table("comment_content")
public class CommentContentDO {

    @PrimaryKey
    private CommentContentKey key;

    private String content;

    public CommentContentDO() {
    }

    public CommentContentDO(CommentContentKey key, String content) {
        this.key = key;
        this.content = content;
    }

    public CommentContentKey getKey() {
        return key;
    }

    public void setKey(CommentContentKey key) {
        this.key = key;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
