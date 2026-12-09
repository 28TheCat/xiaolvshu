package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TRole;

public interface TRoleMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TRole row);

    int insertSelective(TRole row);

    TRole selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TRole row);

    int updateByPrimaryKey(TRole row);
}