package com.xiaohongshu.comment.model.vo;

/** 二级评论及其作者、被回复用户信息。 */
public record FindChildCommentItemRspVO(
        Long commentId,
        Long userId,
        String avatar,
        String nickname,
        String content,
        String imageUrl,
        String createTime,
        Long likeTotal,
        String replyUserName,
        Long replyUserId) {
}
