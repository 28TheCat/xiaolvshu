package com.xiaohongshu.auth.model.dataobject;

/**
 * 角色与权限关联数据对象，对应 {@code t_role_permission_rel} 表。
 */
public class RolePermissionDO {
    private Long roleId;

    private Long permissionId;

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public Long getPermissionId() {
        return permissionId;
    }

    public void setPermissionId(Long permissionId) {
        this.permissionId = permissionId;
    }
}
