package com.xiaohongshu.note.feed;

/** 推荐排序使用的互动计数行。 */
public class FeedEngagementRow {
    private Long noteId;
    private Long likeTotal;
    private Long collectTotal;
    private Long commentTotal;

    public Long getNoteId() { return noteId; }
    public void setNoteId(Long noteId) { this.noteId = noteId; }
    public Long getLikeTotal() { return likeTotal; }
    public void setLikeTotal(Long likeTotal) { this.likeTotal = likeTotal; }
    public Long getCollectTotal() { return collectTotal; }
    public void setCollectTotal(Long collectTotal) { this.collectTotal = collectTotal; }
    public Long getCommentTotal() { return commentTotal; }
    public void setCommentTotal(Long commentTotal) { this.commentTotal = commentTotal; }
}
