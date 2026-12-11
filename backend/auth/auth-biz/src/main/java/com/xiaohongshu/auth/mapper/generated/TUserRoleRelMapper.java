package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TUserRoleRel;

public interface TUserRoleRelMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TUserRoleRel row);

    int insertSelective(TUserRoleRel row);

    TUserRoleRel selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TUserRoleRel row);

    int updateByPrimaryKey(TUserRoleRel row);
}