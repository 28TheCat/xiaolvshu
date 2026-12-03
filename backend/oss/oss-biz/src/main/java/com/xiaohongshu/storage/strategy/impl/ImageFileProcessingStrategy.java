package com.xiaohongshu.storage.strategy.impl;

import com.xiaohongshu.storage.FileProcessingTypes;
import org.springframework.stereotype.Component;

@Component
class ImageFileProcessingStrategy extends MediaFileProcessingStrategy {
    ImageFileProcessingStrategy() {
        super(FileProcessingTypes.IMAGE, 10);
    }
}
