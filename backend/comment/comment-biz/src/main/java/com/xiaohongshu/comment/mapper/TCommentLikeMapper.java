package com.xiaohongshu.comment.mapper;

import com.xiaohongshu.comment.model.dataobject.TCommentLike;
import jakarta.annotation.Generated;

public interface TCommentLikeMapper {
    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment_like")
    int deleteByPrimaryKey(Long id);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment_like")
    int insert(TCommentLike row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment_like")
    int insertSelective(TCommentLike row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment_like")
    TCommentLike selectByPrimaryKey(Long id);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment_like")
    int updateByPrimaryKeySelective(TCommentLike row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment_like")
    int updateByPrimaryKey(TCommentLike row);
}