package com.xiaohongshu.comment.mapper;

import com.xiaohongshu.comment.model.dataobject.TComment;
import jakarta.annotation.Generated;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TCommentMapper {
    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int deleteByPrimaryKey(Long id);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int insert(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int insertSelective(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    TComment selectByPrimaryKey(Long id);

    /** 一级评论的回复数。 */
    Long selectChildCommentTotalById(@Param("commentId") Long commentId);

    /** 原子递增一级评论的回复数。 */
    int incrementChildCommentTotal(@Param("commentId") Long commentId);

    /** 按时间顺序分页查询一级评论下的二级评论。 */
    List<TComment> selectChildPageList(@Param("parentId") Long parentId,
            @Param("offset") long offset, @Param("pageSize") long pageSize);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int updateByPrimaryKeySelective(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int updateByPrimaryKey(TComment row);
}
