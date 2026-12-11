package com.xiaohongshu.storage.service.impl;

import com.google.common.base.Preconditions;
import com.xiaohongshu.storage.strategy.FileProcessingTypes;
import com.xiaohongshu.storage.strategy.MediaTypeDetector;
import com.xiaohongshu.storage.model.ObjectStorage;
import com.xiaohongshu.storage.factory.FileProcessingStrategyFactory;
import com.xiaohongshu.storage.service.FileStorageService;
import com.xiaohongshu.storage.service.MediaStorageService;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** 实现媒体文件校验、上传回滚以及范围读取逻辑。 */
@Slf4j
@Service
public class MediaStorageServiceImpl implements MediaStorageService {
    private final FileStorageService storage;
    private final FileProcessingStrategy imageProcessing;
    private final FileProcessingStrategy videoProcessing;

    /** 注入存储门面并解析图片、视频处理策略。 */
    public MediaStorageServiceImpl(FileStorageService storage, FileProcessingStrategyFactory factory) {
        this.storage = storage;
        this.imageProcessing = factory.getStrategy(FileProcessingTypes.IMAGE);
        this.videoProcessing = factory.getStrategy(FileProcessingTypes.VIDEO);
    }

    /** 校验图片内容并保存至媒体对象命名空间。 */
    @Override
    public UploadedMedia uploadImage(MultipartFile file) throws Exception {
        String contentType = imageProcessing.validate(file);
        UUID id = UUID.randomUUID();
        put(storage.snapshot(), id, file, contentType);
        return new UploadedMedia(key(id), url(id), null);
    }

    /** 上传视频及可选封面；任一对象写入失败时尝试清理本次已写入对象。 */
    @Override
    public UploadedMedia uploadVideo(MultipartFile file, MultipartFile thumbnail) throws Exception {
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
        return new UploadedMedia(key(videoId), url(videoId), coverId == null ? null : url(coverId));
    }

    /** 读取媒体元数据并处理 HEAD、Range 和不可满足范围请求。 */
    @Override
    public MediaDownload open(UUID id, String rangeHeader, boolean headRequest) throws Exception {
        String key = key(id);
        ObjectStorage current = storage.snapshot();
        ObjectStorage.Metadata metadata = current.stat(key);
        if (!MediaTypeDetector.allows(metadata.contentType())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "媒体文件不存在");
        }
        if (headRequest) {
            return new MediaDownload(HttpStatus.OK, metadata, null, null, false);
        }

        ObjectStorage.ByteRange range = null;
        if (rangeHeader != null) {
            try {
                var ranges = HttpRange.parseRanges(rangeHeader);
                if (ranges.size() == 1) {
                    var requested = ranges.get(0);
                    range = new ObjectStorage.ByteRange(
                            requested.getRangeStart(metadata.size()), requested.getRangeEnd(metadata.size()));
                    Preconditions.checkArgument(
                            range.start() < metadata.size() && range.end() >= range.start(),
                            "Unsatisfiable byte range");
                }
            } catch (IllegalArgumentException exception) {
                return new MediaDownload(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE, metadata, null, null, true);
            }
        }

        return new MediaDownload(
                range == null ? HttpStatus.OK : HttpStatus.PARTIAL_CONTENT,
                metadata,
                range,
                current.open(key, range),
                false);
    }

    /** 关闭上传输入流，并将文件写入指定存储快照。 */
    private void put(ObjectStorage target, UUID id, MultipartFile file, String contentType) throws Exception {
        try (var stream = file.getInputStream()) {
            target.put(key(id), stream, file.getSize(), contentType);
        }
    }

    /** 尽力清理失败流程产生的对象，清理失败仅记录日志。 */
    private void deleteAfterFailure(ObjectStorage target, UUID id) {
        try {
            target.delete(key(id));
        } catch (Exception exception) {
            log.warn("Failed to remove incomplete media {} ({})", id, exception.getClass().getSimpleName());
        }
    }

    /** 构造媒体对象在存储桶中的键。 */
    private static String key(UUID id) {
        return "media/" + id;
    }

    /** 构造媒体读取接口的相对访问地址。 */
    private static String url(UUID id) {
        return "/api/media/" + id;
    }
}
