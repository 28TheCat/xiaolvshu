package com.xiaohongshu.search.model.vo;

import com.xiaohongshu.search.api.UserSearchPage;
import java.util.List;
import lombok.Data;

/** 用户搜索响应数据。 */
@Data
public class SearchUserRspVO {

    private List<UserSearchPage.Item> items;

    private UserSearchPage.Pagination pagination;

    /** 从服务层分页结果构建响应 VO。 */
    public static SearchUserRspVO from(UserSearchPage page) {
        SearchUserRspVO vo = new SearchUserRspVO();
        vo.setItems(page.items());
        vo.setPagination(page.pagination());
        return vo;
    }
}
