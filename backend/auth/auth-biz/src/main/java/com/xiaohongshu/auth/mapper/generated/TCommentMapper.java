package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TComment;

public interface TCommentMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TComment row);

    int insertSelective(TComment row);

    TComment selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TComment row);

    int updateByPrimaryKey(TComment row);
}