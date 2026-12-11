package com.xiaohongshu.comment.model.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 全量替换当前用户评论的正文和图片。 */
public record EditCommentReqVO(
        @NotNull @Positive Long commentId,
        String content,
        String imageUrl) {
}
