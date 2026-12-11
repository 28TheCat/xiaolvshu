package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TNote;

public interface TNoteMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TNote row);

    int insertSelective(TNote row);

    TNote selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TNote row);

    int updateByPrimaryKey(TNote row);
}