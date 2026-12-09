package com.xiaohongshu.kv.domain.dataobject;

import java.util.UUID;

import org.springframework.data.cassandra.core.mapping.PrimaryKey;
import org.springframework.data.cassandra.core.mapping.Table;

/** Database entity for note content. */
@Table("note_content")
public class NoteContentDO {

    @PrimaryKey("id")
    private UUID id;

    private String content;

    public NoteContentDO() {
    }

    public NoteContentDO(UUID id, String content) {
        this.id = id;
        this.content = content;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
