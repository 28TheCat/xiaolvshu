package com.xiaohongshu.user.mapper.generated;

import com.xiaohongshu.user.model.dataobject.TUser;

public interface TUserMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TUser row);

    int insertSelective(TUser row);

    TUser selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TUser row);

    int updateByPrimaryKey(TUser row);
}