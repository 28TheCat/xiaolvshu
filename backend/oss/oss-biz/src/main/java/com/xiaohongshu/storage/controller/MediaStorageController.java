package com.xiaohongshu.storage.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.model.ObjectStorage;
import com.xiaohongshu.storage.service.MediaStorageService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** 提供图片与视频上传，以及支持范围请求的媒体读取接口。 */
@RestController
class MediaStorageController {
    private final MediaStorageService mediaService;

    /** 注入媒体存储服务。 */
    MediaStorageController(MediaStorageService mediaService) {
        this.mediaService = mediaService;
    }

    /** 上传图片，并兼容历史单文件上传路径。 */
    @PostMapping(path = {"/upload/single", "/file/upload"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<MediaStorageService.UploadedMedia> uploadImage(@RequestParam("file") MultipartFile file)
            throws Exception {
        return Response.success(mediaService.uploadImage(file));
    }

    /** 上传视频及可选封面图片。 */
    @PostMapping(path = "/upload/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<MediaStorageService.UploadedMedia> uploadVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "thumbnail", required = false) MultipartFile thumbnail)
            throws Exception {
        return Response.success(mediaService.uploadVideo(file, thumbnail));
    }

    /** 读取媒体内容，支持 HEAD、单字节范围及 If-Range 条件请求。 */
    @RequestMapping(path = "/media/{id}", method = {RequestMethod.GET, RequestMethod.HEAD})
    ResponseEntity<StreamingResponseBody> read(
            @PathVariable UUID id,
            @RequestHeader(name = HttpHeaders.RANGE, required = false) String rangeHeader,
            HttpServletRequest request)
            throws Exception {
        boolean headRequest = "HEAD".equals(request.getMethod());
        String ifRange = request.getHeader(HttpHeaders.IF_RANGE);
        var download = mediaService.open(id, ifRange == null ? rangeHeader : null, headRequest);
        var metadata = download.metadata();
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(metadata.contentType()));
        headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
        headers.set("X-Content-Type-Options", "nosniff");

        if (download.unsatisfiableRange()) {
            return ResponseEntity.status(download.status())
                    .header(HttpHeaders.CONTENT_RANGE, "bytes */" + metadata.size())
                    .build();
        }
        if (headRequest) {
            return ResponseEntity.ok().headers(headers).contentLength(metadata.size()).build();
        }
        ObjectStorage.ByteRange range = download.range();
        if (range != null) {
            headers.set(HttpHeaders.CONTENT_RANGE,
                    "bytes " + range.start() + "-" + range.end() + "/" + metadata.size());
        }
        StreamingResponseBody body = output -> {
            try (var stream = download.stream()) {
                stream.transferTo(output);
            }
        };
        return ResponseEntity.status(download.status()).headers(headers)
                .contentLength(range == null ? metadata.size() : range.length()).body(body);
    }
}
