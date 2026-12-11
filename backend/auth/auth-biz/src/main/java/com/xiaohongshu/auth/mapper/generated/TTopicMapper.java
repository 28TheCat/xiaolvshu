package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TTopic;

public interface TTopicMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TTopic row);

    int insertSelective(TTopic row);

    TTopic selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TTopic row);

    int updateByPrimaryKey(TTopic row);
}