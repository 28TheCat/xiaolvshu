package com.xiaohongshu.user.mapper.generated;

import com.xiaohongshu.user.model.dataobject.TFollowing;

public interface TFollowingMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TFollowing row);

    int insertSelective(TFollowing row);

    TFollowing selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TFollowing row);

    int updateByPrimaryKey(TFollowing row);
}