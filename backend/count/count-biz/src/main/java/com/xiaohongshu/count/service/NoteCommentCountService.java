package com.xiaohongshu.count.service;

import com.xiaohongshu.count.mapper.NoteCommentCountMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 幂等消费评论事件，并事务性递增 t_note 上的评论总数。 */
@Service
public class NoteCommentCountService {

    private final NoteCommentCountMapper mapper;

    public NoteCommentCountService(NoteCommentCountMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public void applyComment(String commentId, long noteId) {
        if (commentId == null || commentId.isBlank() || noteId <= 0) {
            throw new IllegalArgumentException("评论计数事件字段无效");
        }
        if (mapper.insertProcessedEvent(commentId, noteId) == 1) {
            if (mapper.incrementCommentTotal(noteId) != 1) {
                throw new IllegalStateException("评论计数对应的笔记不存在: " + noteId);
            }
        }
    }
}
