package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.UserRoleDO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户角色关联数据访问接口（代码生成基础 Mapper），负责 {@code t_user_role_rel} 表的基础增删查操作。
 */
@Mapper
public interface UserRoleDOMapper {
    /**
     * 插入一条用户与角色的关联记录。
     *
     * @param record 用户角色关联数据对象
     * @return 受影响的行数
     */
    int insert(UserRoleDO record);

    /**
     * 根据联合主键查询用户角色关联记录。
     *
     * @param userId 用户 ID
     * @param roleId 角色 ID
     * @return 匹配的用户角色关联对象；不存在时返回 {@code null}
     */
    UserRoleDO selectByPrimaryKey(@Param("userId") Long userId, @Param("roleId") Long roleId);

    /**
     * 查询全部用户角色关联记录。
     *
     * @return 所有用户角色关联记录列表
     */
    List<UserRoleDO> selectAll();

    /**
     * 根据联合主键删除用户角色关联记录。
     *
     * @param userId 用户 ID
     * @param roleId 角色 ID
     * @return 受影响的行数
     */
    int deleteByPrimaryKey(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
