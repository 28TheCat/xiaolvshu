package com.xiaohongshu.storage;

import com.google.common.base.Preconditions;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.factory.FileProcessingStrategyFactory;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
class MediaStorageController {
    private static final Logger log = LoggerFactory.getLogger(MediaStorageController.class);
    private final ObjectStorage storage;
    private final FileProcessingStrategy imageProcessing;
    private final FileProcessingStrategy videoProcessing;

    MediaStorageController(ObjectStorage storage, FileProcessingStrategyFactory factory) {
        this.storage = storage;
        this.imageProcessing = factory.getStrategy(FileProcessingTypes.IMAGE);
        this.videoProcessing = factory.getStrategy(FileProcessingTypes.VIDEO);
    }

    @PostMapping(path = {"/upload/single", "/file/upload"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<UploadedMedia> uploadImage(@RequestParam("file") MultipartFile file) throws Exception {
        String contentType = imageProcessing.validate(file);
        UUID id = UUID.randomUUID();
        put(storage, id, file, contentType);
        return Response.success(new UploadedMedia(key(id), url(id), null));
    }

    @PostMapping(path = "/upload/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<UploadedMedia> uploadVideo(@RequestParam("file") MultipartFile file,
            @RequestParam(name = "thumbnail", required = false) MultipartFile thumbnail) throws Exception {
        String videoType = videoProcessing.validate(file);
        String coverType = thumbnail == null ? null : imageProcessing.validate(thumbnail);
        UUID videoId = UUID.randomUUID();
        UUID coverId = thumbnail == null ? null : UUID.randomUUID();
        ObjectStorage current = storage.snapshot();

        try {
            put(current, videoId, file, videoType);
            if (coverId != null) {
                put(current, coverId, thumbnail, coverType);
            }
        } catch (Exception exception) {
            deleteAfterFailure(current, videoId);
            if (coverId != null) {
                deleteAfterFailure(current, coverId);
            }
            throw exception;
        }
        return Response.success(new UploadedMedia(key(videoId), url(videoId), coverId == null ? null : url(coverId)));
    }

    @RequestMapping(path = "/media/{id}", method = {RequestMethod.GET, RequestMethod.HEAD})
    ResponseEntity<StreamingResponseBody> read(@PathVariable UUID id,
            @RequestHeader(name = HttpHeaders.RANGE, required = false) String rangeHeader,
            HttpServletRequest request) throws Exception {
        String key = key(id);
        ObjectStorage current = storage.snapshot();
        var metadata = current.stat(key);
        if (!MediaTypeDetector.allows(metadata.contentType())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "媒体文件不存在");
        }
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(metadata.contentType()));
        headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
        headers.set("X-Content-Type-Options", "nosniff");
        if ("HEAD".equals(request.getMethod())) {
            return ResponseEntity.ok().headers(headers).contentLength(metadata.size()).build();
        }

        ObjectStorage.ByteRange range = null;
        if (rangeHeader != null && request.getHeader(HttpHeaders.IF_RANGE) == null) {
            try {
                var ranges = HttpRange.parseRanges(rangeHeader);
                if (ranges.size() == 1) {
                    var requested = ranges.get(0);
                    range = new ObjectStorage.ByteRange(requested.getRangeStart(metadata.size()),
                            requested.getRangeEnd(metadata.size()));
                    Preconditions.checkArgument(range.start() < metadata.size() && range.end() >= range.start(),
                            "Unsatisfiable byte range");
                    headers.set(HttpHeaders.CONTENT_RANGE,
                            "bytes " + range.start() + "-" + range.end() + "/" + metadata.size());
                }
            } catch (IllegalArgumentException exception) {
                return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE)
                        .header(HttpHeaders.CONTENT_RANGE, "bytes */" + metadata.size()).build();
            }
        }

        var stream = current.open(key, range);
        return ResponseEntity.status(range == null ? HttpStatus.OK : HttpStatus.PARTIAL_CONTENT).headers(headers)
                .contentLength(range == null ? metadata.size() : range.length()).body(output -> {
                    try (stream) {
                        stream.transferTo(output);
                    }
                });
    }

    private void put(ObjectStorage target, UUID id, MultipartFile file, String contentType) throws Exception {
        try (var stream = file.getInputStream()) {
            target.put(key(id), stream, file.getSize(), contentType);
        }
    }

    private void deleteAfterFailure(ObjectStorage target, UUID id) {
        try {
            target.delete(key(id));
        } catch (Exception exception) {
            log.warn("Failed to remove incomplete media {} ({})", id, exception.getClass().getSimpleName());
        }
    }

    private static String key(UUID id) {
        return "media/" + id;
    }

    private static String url(UUID id) {
        return "/api/media/" + id;
    }

    record UploadedMedia(String key, String url, String coverUrl) {}
}
