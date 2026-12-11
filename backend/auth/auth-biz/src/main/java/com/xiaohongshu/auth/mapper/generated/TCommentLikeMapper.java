package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TCommentLike;

public interface TCommentLikeMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TCommentLike row);

    int insertSelective(TCommentLike row);

    TCommentLike selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TCommentLike row);

    int updateByPrimaryKey(TCommentLike row);
}