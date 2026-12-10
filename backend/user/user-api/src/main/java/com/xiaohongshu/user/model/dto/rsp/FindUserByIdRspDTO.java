package com.xiaohongshu.user.model.dto.rsp;

/** 按用户主键查询返回的基础用户信息。 */
public record FindUserByIdRspDTO(Long id, String nickName, String avatar, String introduction) {
    public FindUserByIdRspDTO(Long id, String nickName, String avatar) {
        this(id, nickName, avatar, null);
    }
}
