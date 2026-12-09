package com.xiaohongshu.search.service.impl;

import java.util.List;

import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchDocumentView;
import com.xiaohongshu.search.api.SearchPage;
import com.xiaohongshu.search.domain.SearchDocument;
import com.xiaohongshu.search.domain.SearchDocumentRepository;
import com.xiaohongshu.search.service.SearchService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.stereotype.Service;

/** Search and indexing use cases. */
@Service
public class SearchServiceImpl implements SearchService {
    private static final int MAX_PAGE_SIZE = 100;

    private final SearchDocumentRepository repository;
    private final ElasticsearchOperations operations;

    public SearchServiceImpl(SearchDocumentRepository repository, ElasticsearchOperations operations) {
        this.repository = repository;
        this.operations = operations;
    }

    @Override
    public SearchPage search(String queryText, String type, String tag, int page, int size) {
        if (page < 1) {
            throw new IllegalArgumentException("page must be greater than or equal to 1");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        String keyword = normalize(queryText);
        String normalizedTag = normalize(tag);
        if (keyword == null && normalizedTag == null) {
            throw new IllegalArgumentException("q or tag is required");
        }

        Criteria criteria = null;
        if (keyword != null) {
            criteria = new Criteria("title").matches(keyword)
                    .or(new Criteria("content").matches(keyword));
        }
        if (type != null && !type.isBlank()) {
            criteria = append(criteria, new Criteria("type").is(type.strip()));
        }
        if (normalizedTag != null) {
            criteria = append(criteria, new Criteria("tags").is(normalizedTag));
        }

        var pageable = PageRequest.of(page - 1, size);
        SearchHits<SearchDocument> hits = operations.search(new CriteriaQuery(criteria, pageable), SearchDocument.class);
        List<SearchDocumentView> items = hits.getSearchHits().stream()
                .map(this::toView)
                .toList();
        long total = hits.getTotalHits();
        int pages = (int) Math.ceil((double) total / size);
        return new SearchPage(items, new SearchPage.Pagination(page, size, total, pages));
    }

    @Override
    public void upsert(String id, SearchDocumentRequest request) {
        repository.save(new SearchDocument(id, request.type().strip(), request.title().strip(),
                request.content(), request.tags(), request.ownerId(), request.publishedAt()));
    }

    @Override
    public void delete(String id) {
        repository.deleteById(id);
    }

    private Criteria append(Criteria current, Criteria next) {
        return current == null ? next : current.and(next);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private SearchDocumentView toView(SearchHit<SearchDocument> hit) {
        SearchDocument document = hit.getContent();
        return new SearchDocumentView(document.getId(), document.getType(), document.getTitle(),
                document.getContent(), document.getTags(), document.getOwnerId(), document.getPublishedAt(),
                hit.getScore());
    }
}
