package com.xiaohongshu.storage.strategy.impl;

import com.xiaohongshu.storage.FileProcessingTypes;
import org.springframework.stereotype.Component;

@Component
class VideoFileProcessingStrategy extends MediaFileProcessingStrategy {
    VideoFileProcessingStrategy() {
        super(FileProcessingTypes.VIDEO, 100);
    }
}
