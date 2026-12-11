package com.xiaohongshu.comment.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 回复评论请求。 */
public record ReplyCommentRequest(
        @NotNull Long noteId,
        @NotNull @Positive Long replyCommentId,
        String content,
        String imageUrl) {
}
