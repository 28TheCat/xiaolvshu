package com.xiaohongshu.search.domain;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

/** Persistence boundary for the search index. */
public interface SearchDocumentRepository extends ElasticsearchRepository<SearchDocument, String> {
}
