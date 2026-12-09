package com.xiaohongshu.kv.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** 评论正文写入请求。 */
public record AddCommentContentReqDTO(
        @NotNull(message = "评论 ID 不能为空") Long noteId,
        @NotBlank(message = "发布年月不能为空") String yearMonth,
        @NotBlank(message = "评论正文 ID 不能为空")
        @Pattern(regexp = "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",
                message = "评论正文 ID 必须是 UUID") String contentId,
        @NotBlank(message = "评论正文不能为空") String content) {
}
