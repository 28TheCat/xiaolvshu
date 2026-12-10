package com.xiaohongshu.search.domain;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface UserSearchDocumentRepository extends ElasticsearchRepository<UserSearchDocument, String> {
}
