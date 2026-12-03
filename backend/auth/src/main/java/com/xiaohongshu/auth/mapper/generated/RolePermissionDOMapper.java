package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.RolePermissionDO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 角色权限关联表数据访问接口（MyBatis 生成），对应 {@code t_role_permission_rel} 表。
 * <p>
 * 提供 {@link RolePermissionDO} 联合主键关联记录的基础插入、查询与删除操作。
 */
@Mapper
public interface RolePermissionDOMapper {
    /**
     * 插入一条角色与权限关联记录。
     *
     * @param record 角色权限关联数据对象
     * @return 受影响的行数
     */
    int insert(RolePermissionDO record);

    /**
     * 根据联合主键查询角色权限关联记录。
     *
     * @param roleId       角色 ID
     * @param permissionId 权限 ID
     * @return 匹配的角色权限关联对象；不存在时返回 {@code null}
     */
    RolePermissionDO selectByPrimaryKey(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);

    /**
     * 查询全部角色权限关联记录。
     *
     * @return 角色权限关联对象列表
     */
    List<RolePermissionDO> selectAll();

    /**
     * 根据联合主键删除角色权限关联记录。
     *
     * @param roleId       角色 ID
     * @param permissionId 权限 ID
     * @return 受影响的行数
     */
    int deleteByPrimaryKey(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);
}
