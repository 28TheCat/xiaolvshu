package com.xiaohongshu.comment.mapper;

import com.xiaohongshu.comment.model.dataobject.TCommentLike;
import com.xiaohongshu.comment.model.dto.CommentLikeEvent;
import jakarta.annotation.Generated;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface TCommentLikeMapper {
    int insertLikes(@Param("events") List<CommentLikeEvent> events);

    @Select("SELECT COUNT(*) FROM t_comment_like WHERE user_id = #{userId} AND comment_id = #{commentId}")
    int countLike(@Param("userId") long userId, @Param("commentId") long commentId);

    int deleteLikes(@Param("events") List<CommentLikeEvent> events);

    int refreshLikeCounts(@Param("commentIds") List<Long> commentIds);

    Long selectLastSequenceForUpdate(@Param("userId") long userId, @Param("commentId") long commentId);

    int saveLastSequences(@Param("events") List<CommentLikeEvent> events);

    /** 查询用户是否已点赞评论。调用前应锁定对应的评论行。 */
    boolean existsByUserIdAndCommentId(@Param("userId") Long userId, @Param("commentId") Long commentId);

    /** 查询用户已点赞的评论 ID，用于重建 Bloom Filter。 */
    List<Long> selectCommentIdsByUserId(@Param("userId") Long userId);

    /** 插入点赞关系。 */
    int insertLike(@Param("userId") Long userId, @Param("commentId") Long commentId);

    /** 删除点赞关系。 */
    int deleteByUserIdAndCommentId(@Param("userId") Long userId, @Param("commentId") Long commentId);

    /** 删除一批已删除评论对应的点赞关系。 */
    int deleteByCommentIds(@Param("commentIds") List<Long> commentIds);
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
