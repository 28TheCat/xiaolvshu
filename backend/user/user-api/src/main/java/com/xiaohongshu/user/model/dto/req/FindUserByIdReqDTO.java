package com.xiaohongshu.user.model.dto.req;

import jakarta.validation.constraints.NotNull;

/** 按用户主键查询公开用户信息的请求参数。 */
public class FindUserByIdReqDTO {
    /** 用户 ID。 */
    @NotNull(message = "用户 ID 不能为空")
    private Long id;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
}
