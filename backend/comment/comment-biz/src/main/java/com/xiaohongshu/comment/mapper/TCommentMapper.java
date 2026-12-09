package com.xiaohongshu.comment.mapper;

import com.xiaohongshu.comment.model.dataobject.TComment;
import jakarta.annotation.Generated;

public interface TCommentMapper {
    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int deleteByPrimaryKey(Long id);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int insert(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int insertSelective(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    TComment selectByPrimaryKey(Long id);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int updateByPrimaryKeySelective(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int updateByPrimaryKey(TComment row);
}