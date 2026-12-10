package com.xiaohongshu.note.model.vo;

import java.util.List;
import lombok.Data;

/** 已发布笔记列表查询响应数据。 */
@Data
public class FindPublishedNoteListRspVO {

    private List<PublishedNoteItemVO> notes;

    /** 下一页游标；没有下一页时为空。 */
    private Long nextCursor;
}
