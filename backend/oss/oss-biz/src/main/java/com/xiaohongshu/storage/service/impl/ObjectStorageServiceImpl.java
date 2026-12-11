package com.xiaohongshu.storage.service.impl;

import com.xiaohongshu.storage.strategy.FileProcessingTypes;
import com.xiaohongshu.storage.factory.FileProcessingStrategyFactory;
import com.xiaohongshu.storage.service.FileStorageService;
import com.xiaohongshu.storage.service.ObjectStorageService;
import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import java.io.InputStream;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** 实现通用对象上传和下载业务。 */
@Service
public class ObjectStorageServiceImpl implements ObjectStorageService {
    private final FileStorageService storage;
    private final FileProcessingStrategy binaryProcessing;

    /** 注入对象存储及通用文件校验策略。 */
    public ObjectStorageServiceImpl(FileStorageService storage, FileProcessingStrategyFactory factory) {
        this.storage = storage;
        this.binaryProcessing = factory.getStrategy(FileProcessingTypes.BINARY);
    }

    /** 校验文件后生成 UUID 键并上传对象。 */
    @Override
    public String upload(MultipartFile file) throws Exception {
        String contentType = binaryProcessing.validate(file);
        String key = UUID.randomUUID().toString();
        try (var stream = file.getInputStream()) {
            storage.put(key, stream, file.getSize(), contentType);
        }
        return key;
    }

    /** 打开对象流；调用方负责关闭返回的流。 */
    @Override
    public InputStream download(UUID key) throws Exception {
        return storage.open(key.toString(), null);
    }
}
