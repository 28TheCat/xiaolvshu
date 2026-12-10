package com.xiaohongshu.dataalign.model.dto;

/** Note publish/delete event emitted to RocketMQ. */
public class NoteOperateMqDTO {
    private Long creatorId;
    private Long noteId;
    /** 0 = delete, 1 = publish. */
    private Integer type;

    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
    public Long getNoteId() { return noteId; }
    public void setNoteId(Long noteId) { this.noteId = noteId; }
    public Integer getType() { return type; }
    public void setType(Integer type) { this.type = type; }
}
