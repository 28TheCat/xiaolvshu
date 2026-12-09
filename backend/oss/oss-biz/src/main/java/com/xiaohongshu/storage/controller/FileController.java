package com.xiaohongshu.storage.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.ObjectStorage;
import com.xiaohongshu.storage.service.FileService;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** 提供通用文件上传、元数据查询、下载和删除接口。 */
@RestController
@RequestMapping("/file")
public class FileController {
    private final FileService fileService;

    /** 注入文件服务。 */
    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    /** 上传文件并返回存储对象键。 */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Response<Map<String, String>> put(@RequestParam("file") MultipartFile file) throws Exception {
        return Response.success(Map.of("key", fileService.upload(file)));
    }

    /** 查询文件元数据。 */
    @GetMapping("/{key}/metadata")
    public Response<ObjectStorage.Metadata> stat(@PathVariable UUID key) throws Exception {
        return Response.success(fileService.metadata(key));
    }

    /** 以流式响应下载文件，避免将完整文件载入内存。 */
    @GetMapping("/{key}")
    public ResponseEntity<StreamingResponseBody> open(@PathVariable UUID key) throws Exception {
        FileService.Download download = fileService.open(key);
        StreamingResponseBody body = output -> {
            try (var input = download.stream()) {
                input.transferTo(output);
            }
        };
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.metadata().contentType()))
                .contentLength(download.metadata().size())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(key.toString()).build().toString())
                .body(body);
    }

    /** 删除指定存储对象。 */
    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable UUID key) throws Exception {
        fileService.delete(key);
        return ResponseEntity.noContent().build();
    }
}
