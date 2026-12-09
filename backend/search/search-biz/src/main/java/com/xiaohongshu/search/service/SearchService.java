package com.xiaohongshu.search.service;

import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchPage;

/** 搜索和索引业务接口。 */
public interface SearchService {
    SearchPage search(String queryText, String type, String tag, int page, int size);

    void upsert(String id, SearchDocumentRequest request);

    void delete(String id);
}
