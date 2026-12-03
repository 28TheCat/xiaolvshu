package com.xiaohongshu.storage.strategy.impl;

import com.xiaohongshu.storage.FileProcessingSupport;
import com.xiaohongshu.storage.FileProcessingTypes;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
class BinaryFileProcessingStrategy implements FileProcessingStrategy {
    private static final int MAX_SIZE_MIB = 20;

    @Override
    public String type() {
        return FileProcessingTypes.BINARY;
    }

    @Override
    public String validate(MultipartFile file) {
        FileProcessingSupport.checkSize(file, MAX_SIZE_MIB);
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
}
