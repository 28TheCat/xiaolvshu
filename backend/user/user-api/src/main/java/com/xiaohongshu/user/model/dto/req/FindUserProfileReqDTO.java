package com.xiaohongshu.user.model.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 按用户主键查询个人主页。 */
public record FindUserProfileReqDTO(@NotNull @Positive Long userId) {
}
