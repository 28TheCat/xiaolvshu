package com.xiaohongshu.count.mapper;

/** MyBatis projection for persisted note counters. */
public class NoteCountRow {
    private Long noteId;
    private Long likeTotal;
    private Long collectTotal;
    private Long commentTotal;

    public NoteCountRow() { }

    public NoteCountRow(Long noteId, Long likeTotal, Long collectTotal, Long commentTotal) {
        this.noteId = noteId;
        this.likeTotal = likeTotal;
        this.collectTotal = collectTotal;
        this.commentTotal = commentTotal;
    }

    public Long getNoteId() { return noteId; }
    public void setNoteId(Long noteId) { this.noteId = noteId; }
    public Long getLikeTotal() { return likeTotal; }
    public void setLikeTotal(Long likeTotal) { this.likeTotal = likeTotal; }
    public Long getCollectTotal() { return collectTotal; }
    public void setCollectTotal(Long collectTotal) { this.collectTotal = collectTotal; }
    public Long getCommentTotal() { return commentTotal; }
    public void setCommentTotal(Long commentTotal) { this.commentTotal = commentTotal; }
}
