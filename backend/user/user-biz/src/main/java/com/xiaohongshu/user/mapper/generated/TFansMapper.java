package com.xiaohongshu.user.mapper.generated;

import com.xiaohongshu.user.model.dataobject.TFans;

public interface TFansMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TFans row);

    int insertSelective(TFans row);

    TFans selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TFans row);

    int updateByPrimaryKey(TFans row);
}