package com.xiaohongshu.count.model.dto.req;

import jakarta.validation.constraints.NotNull;

/** 按用户 ID 查询计数的请求参数。 */
public record FindUserCountsByIdReqDTO(@NotNull Long id) {
}
