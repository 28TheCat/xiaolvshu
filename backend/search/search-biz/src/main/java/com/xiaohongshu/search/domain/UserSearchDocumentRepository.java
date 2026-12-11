package com.xiaohongshu.search.domain;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

/**
 * 用户搜索文档 Elasticsearch 数据访问仓库。
 */
public interface UserSearchDocumentRepository extends ElasticsearchRepository<UserSearchDocument, String> {
}
