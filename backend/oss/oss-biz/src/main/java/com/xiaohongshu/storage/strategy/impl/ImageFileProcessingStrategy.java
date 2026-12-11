package com.xiaohongshu.storage.strategy.impl;

import com.xiaohongshu.storage.strategy.FileProcessingTypes;
import org.springframework.stereotype.Component;

/** 图片处理策略，限制图片大小并校验文件签名。 */
@Component
class ImageFileProcessingStrategy extends MediaFileProcessingStrategy {
    /** 配置图片策略及其最大文件大小。 */
    ImageFileProcessingStrategy() {
        super(FileProcessingTypes.IMAGE, 10);
    }
}
