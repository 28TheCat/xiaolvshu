package com.xiaohongshu.storage;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

public final class FileProcessingSupport {
    private static final long MIB = 1024L * 1024;

    private FileProcessingSupport() {}

    public static void checkSize(MultipartFile file, int maxMiB) {
        if (file.getSize() > maxMiB * MIB) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "文件大小不能超过 " + maxMiB + " MB");
        }
    }
}
