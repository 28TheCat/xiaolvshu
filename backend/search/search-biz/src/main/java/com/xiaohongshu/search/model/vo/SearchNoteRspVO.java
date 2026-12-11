package com.xiaohongshu.search.model.vo;

import com.xiaohongshu.search.api.NoteSearchPage;
import java.util.List;
import lombok.Data;

/** 笔记搜索响应数据。 */
@Data
public class SearchNoteRspVO {

    private List<NoteSearchPage.Item> items;

    private NoteSearchPage.Pagination pagination;

    /** 从服务层分页结果构建响应 VO。 */
    public static SearchNoteRspVO from(NoteSearchPage page) {
        SearchNoteRspVO vo = new SearchNoteRspVO();
        vo.setItems(page.items());
        vo.setPagination(page.pagination());
        return vo;
    }
}
