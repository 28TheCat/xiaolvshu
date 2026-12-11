package com.xiaohongshu.storage.strategy.impl;

import com.xiaohongshu.storage.strategy.FileProcessingSupport;
import com.xiaohongshu.storage.strategy.FileProcessingTypes;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/** 对通用二进制文件执行大小限制并使用默认 MIME 类型。 */
@Component
class BinaryFileProcessingStrategy implements FileProcessingStrategy {
    private static final int MAX_SIZE_MIB = 20;

    /** 返回通用二进制策略标识。 */
    @Override
    public String type() {
        return FileProcessingTypes.BINARY;
    }

    /** 校验文件大小并返回通用二进制 MIME 类型。 */
    @Override
    public String validate(MultipartFile file) {
        FileProcessingSupport.checkSize(file, MAX_SIZE_MIB);
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
}
