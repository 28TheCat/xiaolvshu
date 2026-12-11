package com.xiaohongshu.storage.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.model.ObjectStorage;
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

/**
 * 通用文件存储 REST 控制器。
 *
 * <p>对外提供文件上传、元数据查询、流式下载以及对象删除等 HTTP 接口。
 */
@RestController
@RequestMapping("/file")
public class FileController {
    private final FileService fileService;

    /**
     * 构造文件控制器。
     *
     * @param fileService 通用文件业务服务
     */
    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    /**
     * 上传文件并返回生成的存储对象键。
     *
     * @param file 待上传的 Multipart 文件
     * @return 包含对象键（{@code key}）的统一成功响应
     * @throws Exception 当文件为空或存储写入失败时抛出
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Response<Map<String, String>> put(@RequestParam("file") MultipartFile file) throws Exception {
        return Response.success(Map.of("key", fileService.upload(file)));
    }

    /**
     * 查询指定对象的元数据信息。
     *
     * @param key 对象唯一标识 UUID
     * @return 包含对象元数据的统一成功响应
     * @throws Exception 当对象不存在或查询失败时抛出
     */
    @GetMapping("/{key}/metadata")
    public Response<ObjectStorage.Metadata> stat(@PathVariable UUID key) throws Exception {
        return Response.success(fileService.metadata(key));
    }

    /**
     * 以流式响应下载指定文件，避免将完整文件内容载入内存。
     *
     * @param key 对象唯一标识 UUID
     * @return 包含文件流及 Content-Type、Content-Length、Content-Disposition 头的响应实体
     * @throws Exception 当对象不存在或打开流失败时抛出
     */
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

    /**
     * 删除指定存储对象。
     *
     * @param key 对象唯一标识 UUID
     * @return HTTP 204 No Content 响应
     * @throws Exception 当底层存储删除失败时抛出
     */
    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable UUID key) throws Exception {
        fileService.delete(key);
        return ResponseEntity.noContent().build();
    }
}
