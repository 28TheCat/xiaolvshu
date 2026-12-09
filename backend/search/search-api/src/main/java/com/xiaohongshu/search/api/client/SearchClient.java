package com.xiaohongshu.search.api.client;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.search.api.SearchDocumentRequest;
import com.xiaohongshu.search.api.SearchPage;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/** Service-to-service API for the search service. */
@FeignClient(name = "search", path = "/search")
public interface SearchClient {

    @GetMapping
    Response<SearchPage> search(@RequestParam(required = false) String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size);

    @PutMapping("/documents/{id}")
    Response<Void> upsert(@PathVariable String id, @RequestBody SearchDocumentRequest document);

    @DeleteMapping("/documents/{id}")
    Response<Void> delete(@PathVariable String id);
}
