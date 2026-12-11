package com.xiaohongshu.kv.dto.req;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** 批量查询评论正文请求。 */
public record BatchFindCommentContentReqDTO(
        @NotNull(message = "笔记 ID 不能为空") Long noteId,
        @NotEmpty(message = "评论内容 Key 集合不能为空") List<@Valid FindCommentContentReqDTO> commentContentKeys) {
}
