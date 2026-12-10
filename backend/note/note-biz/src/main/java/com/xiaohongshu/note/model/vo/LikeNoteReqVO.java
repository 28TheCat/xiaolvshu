package com.xiaohongshu.note.model.vo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 点赞笔记请求参数。 */
@Data
public class LikeNoteReqVO {
    @NotNull(message = "笔记 ID 不能为空")
    private Long id;
}
