package com.xiaohongshu.comment.model.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 评论点赞操作请求。 */
public record CommentLikeReqVO(
        @NotNull(message = "评论 ID 不能为空") @Positive(message = "评论 ID 必须大于 0") Long commentId) {
}
