package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TRolePermissionRel;

public interface TRolePermissionRelMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TRolePermissionRel row);

    int insertSelective(TRolePermissionRel row);

    TRolePermissionRel selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TRolePermissionRel row);

    int updateByPrimaryKey(TRolePermissionRel row);
}