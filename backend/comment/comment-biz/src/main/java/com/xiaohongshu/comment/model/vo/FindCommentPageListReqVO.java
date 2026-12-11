package com.xiaohongshu.comment.model.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 一级评论分页查询请求。 */
public record FindCommentPageListReqVO(
        @NotNull(message = "笔记 ID 不能为空") @Positive(message = "笔记 ID 必须大于 0") Long noteId,
        @NotNull(message = "页码不能为空") @Positive(message = "页码必须大于 0") Integer pageNo) {
}
