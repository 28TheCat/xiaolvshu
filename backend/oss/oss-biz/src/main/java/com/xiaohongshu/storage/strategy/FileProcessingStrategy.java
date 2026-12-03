package com.xiaohongshu.storage.strategy;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

public interface FileProcessingStrategy {
    String type();

    /** Validates an upload and returns the content type to persist. */
    String validate(MultipartFile file) throws IOException;
}
