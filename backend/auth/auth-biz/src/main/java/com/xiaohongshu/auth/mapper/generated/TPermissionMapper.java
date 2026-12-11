package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TPermission;

public interface TPermissionMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TPermission row);

    int insertSelective(TPermission row);

    TPermission selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TPermission row);

    int updateByPrimaryKey(TPermission row);
}