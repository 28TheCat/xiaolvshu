package com.xiaohongshu.note.model.vo;

import jakarta.validation.constraints.NotNull;

/** 将笔记设置为仅自己可见的请求参数。 */
public class UpdateNoteVisibleOnlyMeReqVO {
    @NotNull(message = "笔记 ID 不能为空")
    private Long id;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
