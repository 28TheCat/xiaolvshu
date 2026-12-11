package com.xiaohongshu.storage.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.api.FileFeignApi;
import com.xiaohongshu.storage.service.CoverThumbnailService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
class CoverThumbnailController {
    private final CoverThumbnailService covers;

    CoverThumbnailController(CoverThumbnailService covers) {
        this.covers = covers;
    }

    // Internal service call. The gateway only routes the read endpoint.
    @PostMapping(path = FileFeignApi.PREPARE_COVER, consumes = MediaType.TEXT_PLAIN_VALUE)
    Response<String> prepare(@RequestBody String source) throws Exception {
        return Response.success(covers.prepare(source));
    }

    @RequestMapping(path = "/media/cover-v1/{id:[0-9a-f]{64}}.jpg",
            method = {RequestMethod.GET, RequestMethod.HEAD})
    ResponseEntity<StreamingResponseBody> read(@PathVariable String id, HttpServletRequest request) throws Exception {
        boolean head = "HEAD".equals(request.getMethod());
        var file = covers.open(id, head);
        var response = ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).contentLength(file.size())
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic().immutable());
        if (head) return response.build();
        return response.body(output -> {
            try (var input = file.stream()) {
                input.transferTo(output);
            }
        });
    }
}
