package com.xiaohongshu.note.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

/** 查询当前登录用户笔记列表的请求参数。 */
public record FindMyNotesRequest(
        @Positive Long cursor,
        @Min(1) @Max(100) Integer size) {

    /** 返回生效的分页大小，未传时默认 20。 */
    public int resolveSize() {
        return size == null ? 20 : size;
    }
}
