package com.xiaohongshu.count.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/** 从现有评论表读取笔记评论总数。 */
@Mapper
public interface NoteCommentCountMapper {

    /** 查询笔记下一级评论数，与评论列表分页口径一致。 */
    Long selectTopLevelCommentTotal(@Param("noteId") long noteId);

    /** 将一级评论的二级评论总数校准为评论表中的真实数量。 */
    int setChildCommentTotal(@Param("parentId") long parentId, @Param("count") long count);

    /** 直接从评论表计算一级评论下的二级评论数量。 */
    Long countChildCommentsByParentId(@Param("parentId") long parentId);

    /** 按笔记 ID 批量读取 MySQL 中的点赞、收藏和评论计数。 */
    List<NoteCountRow> selectNoteCountsByIds(@Param("noteIds") List<Long> noteIds);

}
