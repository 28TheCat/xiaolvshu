package com.xiaohongshu.note.model.vo;

import com.xiaohongshu.note.api.NoteCursorPage;
import com.xiaohongshu.note.api.NoteSummaryView;
import java.util.List;
import lombok.Data;

/** 当前登录用户笔记列表查询响应数据。 */
@Data
public class FindMyNoteListRspVO {

    private List<NoteSummaryView> items;

    /** 下一页游标；没有下一页时为空。 */
    private Long nextCursor;

    /** 是否还有更多数据。 */
    private boolean hasMore;

    /** 从服务层分页结果构建响应 VO。 */
    public static FindMyNoteListRspVO from(NoteCursorPage page) {
        FindMyNoteListRspVO vo = new FindMyNoteListRspVO();
        vo.setItems(page.items());
        vo.setNextCursor(page.nextCursor());
        vo.setHasMore(page.hasMore());
        return vo;
    }
}
