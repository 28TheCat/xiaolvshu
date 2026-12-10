package com.xiaohongshu.note.model.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/** 已发布笔记列表查询请求参数。 */
@Data
public class FindPublishedNoteListReqVO {

    @NotNull(message = "查询用户 ID 不能为空")
    @Positive(message = "查询用户 ID 必须大于 0")
    private Long userId;

    /** 分页游标；为空时查询第一页。 */
    private Long cursor;
}
