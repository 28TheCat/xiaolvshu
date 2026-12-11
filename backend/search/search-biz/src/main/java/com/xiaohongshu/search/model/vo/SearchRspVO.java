package com.xiaohongshu.search.model.vo;

import com.xiaohongshu.search.api.SearchDocumentView;
import com.xiaohongshu.search.api.SearchPage;
import java.util.List;
import lombok.Data;

/** 综合搜索响应数据。 */
@Data
public class SearchRspVO {

    private List<SearchDocumentView> items;

    private SearchPage.Pagination pagination;

    /** 从服务层分页结果构建响应 VO。 */
    public static SearchRspVO from(SearchPage page) {
        SearchRspVO vo = new SearchRspVO();
        vo.setItems(page.items());
        vo.setPagination(page.pagination());
        return vo;
    }
}
