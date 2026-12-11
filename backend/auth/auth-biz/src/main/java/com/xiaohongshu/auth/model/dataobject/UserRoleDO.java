package com.xiaohongshu.auth.model.dataobject;

/**
 * 用户与角色关联数据对象，对应 {@code t_user_role_rel} 表。
 */
public class UserRoleDO {
    private Long userId;

    private Long roleId;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }
}
