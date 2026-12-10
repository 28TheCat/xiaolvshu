package com.xiaohongshu.kv.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** 评论正文复合主键。 */
public record FindCommentContentReqDTO(
        @NotNull Long noteId,
        @NotBlank String yearMonth,
        @NotBlank String contentId) {
}
