package com.xiaohongshu.comment.model.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 置顶或取消置顶一级评论的请求。 */
public record TopCommentReqVO(
        @NotNull @Positive Long commentId,
        @NotNull Boolean isTop) {
}
