package com.xiaohongshu.kv.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** 评论正文复合主键。 */
public record FindCommentContentReqDTO(
        @NotBlank String yearMonth,
        @NotBlank
        @Pattern(regexp = "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}",
                message = "评论正文 ID 必须是 UUID") String contentId) {
}
