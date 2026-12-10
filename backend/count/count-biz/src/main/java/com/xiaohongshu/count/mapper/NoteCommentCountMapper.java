package com.xiaohongshu.count.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 持久化笔记评论总数及已处理的评论事件。 */
@Mapper
public interface NoteCommentCountMapper {

    /** 仅首次写入评论事件 ID；重复消息返回 0。 */
    int insertProcessedEvent(@Param("eventId") String eventId, @Param("noteId") long noteId);

    /** 原子递增笔记行上的评论总数。 */
    int incrementCommentTotal(@Param("noteId") long noteId);
}
