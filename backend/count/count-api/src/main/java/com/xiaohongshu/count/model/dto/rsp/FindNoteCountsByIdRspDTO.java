package com.xiaohongshu.count.model.dto.rsp;

/** 单篇笔记的互动计数。 */
public record FindNoteCountsByIdRspDTO(Long noteId, Long likeTotal, Long collectTotal, Long commentTotal) { }
