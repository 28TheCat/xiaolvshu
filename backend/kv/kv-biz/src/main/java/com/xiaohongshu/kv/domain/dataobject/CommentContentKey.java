package com.xiaohongshu.kv.domain.dataobject;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.cassandra.core.cql.PrimaryKeyType;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyClass;
import org.springframework.data.cassandra.core.mapping.PrimaryKeyColumn;

/** Composite primary key for comment_content. */
@PrimaryKeyClass
public class CommentContentKey implements Serializable {

    @PrimaryKeyColumn(name = "note_id", ordinal = 0, type = PrimaryKeyType.PARTITIONED)
    private Long noteId;

    @PrimaryKeyColumn(name = "year_month", ordinal = 1, type = PrimaryKeyType.PARTITIONED)
    private String yearMonth;

    @PrimaryKeyColumn(name = "content_id", ordinal = 2, type = PrimaryKeyType.CLUSTERED)
    private UUID contentId;

    public CommentContentKey() {
    }

    public CommentContentKey(Long noteId, String yearMonth, UUID contentId) {
        this.noteId = noteId;
        this.yearMonth = yearMonth;
        this.contentId = contentId;
    }

    public Long getNoteId() {
        return noteId;
    }

    public void setNoteId(Long noteId) {
        this.noteId = noteId;
    }

    public String getYearMonth() {
        return yearMonth;
    }

    public void setYearMonth(String yearMonth) {
        this.yearMonth = yearMonth;
    }

    public UUID getContentId() {
        return contentId;
    }

    public void setContentId(UUID contentId) {
        this.contentId = contentId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CommentContentKey that)) {
            return false;
        }
        return Objects.equals(noteId, that.noteId)
                && Objects.equals(yearMonth, that.yearMonth)
                && Objects.equals(contentId, that.contentId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(noteId, yearMonth, contentId);
    }
}
