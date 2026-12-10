package com.xiaohongshu.comment.model.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 二级评论分页查询请求。 */
public record FindChildCommentPageListReqVO(
        @NotNull(message = "父评论 ID 不能为空") @Positive(message = "父评论 ID 必须大于 0") Long parentCommentId,
        @NotNull(message = "页码不能为空") @Positive(message = "页码必须大于 0") Integer pageNo) {
}
