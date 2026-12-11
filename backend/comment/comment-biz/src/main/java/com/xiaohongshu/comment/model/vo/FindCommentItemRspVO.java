package com.xiaohongshu.comment.model.vo;

/** 一级评论及其作者、最早回复信息。 */
public record FindCommentItemRspVO(
        Long commentId,
        Long userId,
        String avatar,
        String nickname,
        String content,
        String imageUrl,
        String createTime,
        Long likeTotal,
        Long childCommentTotal,
        FindChildCommentItemRspVO firstReplyComment,
        boolean isTop,
        boolean liked) {

    public FindCommentItemRspVO(Long commentId, Long userId, String avatar, String nickname, String content,
            String imageUrl, String createTime, Long likeTotal, Long childCommentTotal,
            FindChildCommentItemRspVO firstReplyComment, boolean isTop) {
        this(commentId, userId, avatar, nickname, content, imageUrl, createTime, likeTotal, childCommentTotal,
                firstReplyComment, isTop, false);
    }
}
