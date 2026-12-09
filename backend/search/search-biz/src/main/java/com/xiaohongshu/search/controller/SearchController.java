package com.xiaohongshu.search.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchPage;
import com.xiaohongshu.search.service.SearchService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Search API and index maintenance endpoints. */
@Validated
@RestController
@RequestMapping("/search")
public class SearchController {
    private final SearchService service;

    public SearchController(SearchService service) {
        this.service = service;
    }

    @GetMapping
    public Response<SearchPage> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "1") @Positive int page,
            @RequestParam(defaultValue = "20") @Positive int size) {
        return Response.success(service.search(q, type, tag, page, size));
    }

    @PutMapping("/documents/{id}")
    public Response<Void> upsert(@PathVariable @NotBlank String id, @Valid @RequestBody SearchDocumentRequest request) {
        service.upsert(id, request);
        return Response.success();
    }

    @DeleteMapping("/documents/{id}")
    public Response<Void> delete(@PathVariable @NotBlank String id) {
        service.delete(id);
        return Response.success();
    }
}
