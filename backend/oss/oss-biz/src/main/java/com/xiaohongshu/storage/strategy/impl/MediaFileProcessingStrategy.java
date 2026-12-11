package com.xiaohongshu.storage.strategy.impl;

import java.io.IOException;

import com.xiaohongshu.storage.strategy.FileProcessingSupport;
import com.xiaohongshu.storage.strategy.MediaTypeDetector;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** 图片和视频文件处理策略共用的校验实现。 */
abstract class MediaFileProcessingStrategy implements FileProcessingStrategy {
    private final String type;
    private final int maxSizeMiB;

    /** 配置媒体类别和单文件大小上限。 */
    MediaFileProcessingStrategy(String type, int maxSizeMiB) {
        this.type = type;
        this.maxSizeMiB = maxSizeMiB;
    }

    /** 返回当前媒体策略的注册类型。 */
    @Override
    public final String type() {
        return type;
    }

    /** 验证文件非空、大小及文件头签名，并返回识别出的 MIME 类型。 */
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
