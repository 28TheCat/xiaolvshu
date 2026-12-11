package com.xiaohongshu.comment.mapper;

import com.xiaohongshu.comment.model.dataobject.TComment;
import jakarta.annotation.Generated;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TCommentMapper {
    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int deleteByPrimaryKey(Long id);

    /** 删除一级评论下全部二级评论。 */
    int deleteByParentId(@Param("parentId") Long parentId);

    /** 批量删除评论。 */
    int deleteByIds(@Param("commentIds") List<Long> commentIds);

    /** 查询直接回复指定评论的二级评论。 */
    List<TComment> selectByReplyCommentId(@Param("commentId") Long commentId);

    /** 查询一级评论下全部二级评论。 */
    List<TComment> selectChildrenByParentId(@Param("parentId") Long parentId);

    /** 查询一级评论下当前回复数。 */
    Long countChildCommentsByParentId(@Param("parentId") Long parentId);

    /** 将一级评论回复计数校准为表内实际数量。 */
    int setChildCommentTotal(@Param("commentId") Long commentId, @Param("count") long count);

    /** 更新一级评论置顶状态；置顶时同时取消该笔记其他一级评论的置顶。 */
    int setTopLevelCommentStatus(@Param("noteId") Long noteId, @Param("commentId") Long commentId,
            @Param("isTop") boolean isTop);

    /** 更新评论正文是否为空、图片和更新时间。 */
    int updateCommentContentFields(@Param("commentId") Long commentId,
            @Param("contentUuid") String contentUuid, @Param("contentEmpty") boolean contentEmpty,
            @Param("imageUrl") String imageUrl, @Param("updateTime") java.time.LocalDateTime updateTime);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int insert(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int insertSelective(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    TComment selectByPrimaryKey(Long id);

    /** 锁定评论行，串行处理同一评论的点赞关系和计数。 */
    Long selectIdForUpdate(@Param("commentId") Long commentId);

    /** 按主键升序锁定一批评论，避免并发批次以不同顺序申请行锁。 */
    List<Long> selectIdsForUpdate(@Param("commentIds") List<Long> commentIds);

    /** 原子增加评论点赞数。 */
    int incrementLikeTotal(@Param("commentId") Long commentId);

    /** 原子减少评论点赞数，避免计数变为负数。 */
    int decrementLikeTotal(@Param("commentId") Long commentId);

    /** 批量写入评论记录。 */
    int batchInsertPublishedComments(@Param("comments") List<TComment> comments);

    /** 按评论 ID 批量查询回复关系所需字段。 */
    List<TComment> selectByCommentIds(@Param("commentIds") List<Long> commentIds);

    /** 一级评论的回复数。 */
    Long selectChildCommentTotalById(@Param("commentId") Long commentId);

    /** 原子递增一级评论的回复数。 */
    int incrementChildCommentTotal(@Param("commentId") Long commentId);

    /** 批量增加一级评论的子评论数。 */
    int incrementChildCommentTotalByCount(@Param("commentId") Long commentId, @Param("count") int count);

    /** 按时间顺序分页查询一级评论下的二级评论。 */
    List<TComment> selectChildPageList(@Param("parentId") Long parentId,
            @Param("offset") long offset, @Param("pageSize") long pageSize);

    List<TComment> selectChildByIds(@Param("parentId") Long parentId,
            @Param("commentIds") List<Long> commentIds);

    Long selectTopLevelCommentTotal(@Param("noteId") Long noteId);

    List<TComment> selectTopLevelPageList(@Param("noteId") Long noteId,
            @Param("offset") long offset, @Param("pageSize") long pageSize);

    List<TComment> selectTopLevelByIds(@Param("commentIds") List<Long> commentIds);

    List<TComment> selectFirstReplies(@Param("parentIds") List<Long> parentIds);

    /** 批量查询评论计数缓存缺失时的数据库基准值。 */
    List<TComment> selectCommentCountByIds(@Param("commentIds") List<Long> commentIds);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int updateByPrimaryKeySelective(TComment row);

    @Generated(value="org.mybatis.generator.api.MyBatisGenerator", comments="Source Table: t_comment")
    int updateByPrimaryKey(TComment row);
}
