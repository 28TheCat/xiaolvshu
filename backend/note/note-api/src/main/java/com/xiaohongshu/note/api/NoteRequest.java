package com.xiaohongshu.note.api;

import jakarta.validation.constraints.NotBlank;

/** 创建或更新笔记正文的请求参数。 */
public record NoteRequest(@NotBlank(message = "笔记正文不能为空") String content) {}
