package com.xiaohongshu.search.domain;

import java.util.List;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface NoteSearchDocumentRepository extends ElasticsearchRepository<NoteSearchDocument, String> {
    long countByCreatorId(Long creatorId);
    List<NoteSearchDocument> findAllByCreatorId(Long creatorId);
}
