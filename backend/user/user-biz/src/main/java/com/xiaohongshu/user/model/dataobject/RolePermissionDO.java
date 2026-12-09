package com.xiaohongshu.user.model.dataobject;

import lombok.Data;

/**
 * 角色与权限关联数据对象，对应 {@code t_role_permission_rel} 表。
 */
@Data
public class RolePermissionDO {
    private Long roleId;

    private Long permissionId;
}
