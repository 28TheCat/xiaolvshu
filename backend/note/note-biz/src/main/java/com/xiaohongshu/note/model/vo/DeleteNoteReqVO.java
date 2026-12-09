package com.xiaohongshu.note.model.vo;

import jakarta.validation.constraints.NotNull;

/** 笔记删除接口的请求参数。 */
public class DeleteNoteReqVO {
    @NotNull(message = "笔记 ID 不能为空")
    private Long id;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
