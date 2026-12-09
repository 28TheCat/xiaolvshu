package com.xiaohongshu.comment.api;

import jakarta.validation.constraints.NotNull;

/** 发布评论请求，供 HTTP 调用方与评论服务共用。 */
public record PublishCommentRequest(
        @NotNull(message = "笔记 ID 不能为空") Long noteId,
        String content,
        String imageUrl,
        Long replyCommentId) {}
