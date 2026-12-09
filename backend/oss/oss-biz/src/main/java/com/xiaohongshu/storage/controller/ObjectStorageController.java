package com.xiaohongshu.storage.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.service.ObjectStorageService;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** 提供通用对象的上传及下载接口。 */
@RestController
@RequestMapping("/objects")
class ObjectStorageController {
    private final ObjectStorageService objectStorageService;

    /** 注入对象存储业务服务。 */
    ObjectStorageController(ObjectStorageService objectStorageService) {
        this.objectStorageService = objectStorageService;
    }

    /** 上传通用文件并返回对象键。 */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<Map<String, String>> upload(@RequestParam("file") MultipartFile file) throws Exception {
        return Response.success(Map.of("key", objectStorageService.upload(file)));
    }

    /** 下载指定对象并以流式响应返回。 */
    @GetMapping("/{key}")
    ResponseEntity<StreamingResponseBody> download(@PathVariable UUID key) throws Exception {
        var stream = objectStorageService.download(key);
        StreamingResponseBody body = output -> {
            try (stream) {
                stream.transferTo(output);
            }
        };
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment").body(body);
    }
}
