package com.xiaohongshu.storage.strategy;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** 文件处理策略共用的基础校验工具。 */
public final class FileProcessingSupport {
    private static final long MIB = 1024L * 1024;

    /** 禁止实例化工具类。 */
    private FileProcessingSupport() {}

    /** 校验上传文件未超过指定的 MiB 大小上限。 */
    public static void checkSize(MultipartFile file, int maxMiB) {
        if (file.getSize() > maxMiB * MIB) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "文件大小不能超过 " + maxMiB + " MB");
        }
    }
}
