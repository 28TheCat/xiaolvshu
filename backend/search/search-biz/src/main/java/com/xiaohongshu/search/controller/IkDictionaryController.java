package com.xiaohongshu.search.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.search.api.IkDictionaryRequest;
import com.xiaohongshu.search.api.IkDictionaryView;
import com.xiaohongshu.search.service.IkDictionaryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Management API and line-oriented remote feed for Elasticsearch IK nodes. */
@RestController
@RequestMapping("/search/ik/dictionary")
public class IkDictionaryController {
    private final IkDictionaryService service;

    public IkDictionaryController(IkDictionaryService service) {
        this.service = service;
    }

    @GetMapping
    public Response<IkDictionaryView> getDictionary() {
        return Response.success(service.getDictionary());
    }

    /** Replace the complete custom dictionary. IK nodes reload it through remote_ext_dict polling. */
    @PutMapping
    public Response<IkDictionaryView> replaceDictionary(@Valid @RequestBody IkDictionaryRequest request) {
        return Response.success(service.replaceDictionary(request.words()));
    }

    /** Plain UTF-8, one term per line, with validators required by IK's remote dictionary monitor. */
    @GetMapping(value = "/remote", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> getRemoteDictionary() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8));
        headers.setCacheControl(CacheControl.noCache().getHeaderValue());
        headers.setETag(service.getEtag());
        headers.setLastModified(service.getLastModified());
        return ResponseEntity.ok().headers(headers).body(service.getRemoteDictionary());
    }
}
