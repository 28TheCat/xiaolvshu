package com.xiaohongshu.auth.mapper;

import com.xiaohongshu.auth.model.dataobject.PermissionDO;
import com.xiaohongshu.auth.model.dataobject.RoleDO;
import com.xiaohongshu.auth.model.dataobject.RolePermissionDO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 权限与角色查询 Mapper，用于为认证与鉴权组件加载有效用户的 RBAC 角色及权限编码集合。
 */
@Mapper
public interface PermissionMapper {
    /**
     * 查询指定有效用户拥有的全部去重角色编码。
     *
     * @param userId 用户 ID
     * @return 角色编码列表（仅包含状态正常且未逻辑删除的用户）
     */
    List<String> findRoles(@Param("userId") String userId);

    /**
     * 查询指定有效用户通过所属角色获得的全部去重权限编码。
     *
     * @param userId 用户 ID
     * @return 权限编码列表（仅包含状态正常且未逻辑删除的用户）
     */
    List<String> findPermissions(@Param("userId") String userId);

    /**
     * 查询所有启用且未逻辑删除的角色记录。
     *
     * @return 有效角色列表
     */
    List<RoleDO> findEnabledRoles();

    /**
     * 查询所有启用且未逻辑删除的权限记录。
     *
     * @return 有效权限列表
     */
    List<PermissionDO> findEnabledPermissions();

    /**
     * 查询全部角色与权限关联记录。
     *
     * @return 角色-权限关联列表
     */
    List<RolePermissionDO> findAllRolePermissions();
}
