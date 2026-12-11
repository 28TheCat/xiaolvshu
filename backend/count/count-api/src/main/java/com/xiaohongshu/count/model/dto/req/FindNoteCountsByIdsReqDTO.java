package com.xiaohongshu.count.model.dto.req;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 按笔记 ID 批量查询计数。 */
public record FindNoteCountsByIdsReqDTO(@NotEmpty @Size(max = 20) List<@Positive Long> noteIds) { }
