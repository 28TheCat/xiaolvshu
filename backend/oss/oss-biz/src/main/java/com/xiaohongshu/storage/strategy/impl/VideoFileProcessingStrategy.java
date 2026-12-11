package com.xiaohongshu.storage.strategy.impl;

import com.xiaohongshu.storage.strategy.FileProcessingTypes;
import org.springframework.stereotype.Component;

/** 视频处理策略，限制视频大小并校验文件签名。 */
@Component
class VideoFileProcessingStrategy extends MediaFileProcessingStrategy {
    /** 配置视频策略及其最大文件大小。 */
    VideoFileProcessingStrategy() {
        super(FileProcessingTypes.VIDEO, 100);
    }
}
