package com.xiaohongshu.note.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 更新笔记的完整内容和元数据。 */
public record UpdateNoteRequest(
        @NotNull(message = "笔记 ID 不能为空") Long id,
        @NotNull(message = "笔记类型不能为空") Integer type,
        String videoUri,
        List<@NotBlank(message = "图片地址不能为空") String> imgUris,
        @NotBlank(message = "笔记标题不能为空") @Size(max = 100, message = "标题不能超过100个字符") String title,
        @NotBlank(message = "笔记内容不能为空") @Size(max = 2000, message = "正文不能超过2000个字符") String content,
        Long topicId) {}
