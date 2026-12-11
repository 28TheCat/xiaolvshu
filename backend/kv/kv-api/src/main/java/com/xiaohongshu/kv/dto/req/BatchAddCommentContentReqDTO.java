package com.xiaohongshu.kv.dto.req;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** 批量新增评论正文请求。 */
public record BatchAddCommentContentReqDTO(
        @NotEmpty(message = "评论内容集合不能为空")
        List<@Valid AddCommentContentReqDTO> comments) {
}
