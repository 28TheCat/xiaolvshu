package com.xiaohongshu.kv.dto.req;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateNoteContentReqDTO(
        @NotNull(message = "笔记内容 UUID 不能为空") UUID uuid,
        @NotBlank(message = "笔记内容不能为空") String content) {
}
