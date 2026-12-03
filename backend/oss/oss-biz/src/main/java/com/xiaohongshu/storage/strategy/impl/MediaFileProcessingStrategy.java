package com.xiaohongshu.storage.strategy.impl;

import java.io.IOException;

import com.xiaohongshu.storage.FileProcessingSupport;
import com.xiaohongshu.storage.MediaTypeDetector;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

abstract class MediaFileProcessingStrategy implements FileProcessingStrategy {
    private final String type;
    private final int maxSizeMiB;

    MediaFileProcessingStrategy(String type, int maxSizeMiB) {
        this.type = type;
        this.maxSizeMiB = maxSizeMiB;
    }

    @Override
    public final String type() {
        return type;
    }

    @Override
    public final String validate(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请选择非空文件");
        }
        FileProcessingSupport.checkSize(file, maxSizeMiB);
        String contentType = MediaTypeDetector.detect(file, type + "/");
        if (contentType == null) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "不支持的文件格式");
        }
        return contentType;
    }
}
