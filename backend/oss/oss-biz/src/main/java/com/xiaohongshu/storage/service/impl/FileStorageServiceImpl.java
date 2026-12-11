package com.xiaohongshu.storage.service.impl;

import com.xiaohongshu.storage.model.ObjectStorage;
import com.xiaohongshu.storage.service.FileStorageService;
import com.xiaohongshu.storage.strategy.FileStorageStrategy;
import java.io.InputStream;
import org.springframework.aop.scope.ScopedObject;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/** 委托选定的云存储策略，并为多步操作提供稳定配置快照。 */
@Service
public class FileStorageServiceImpl implements FileStorageService {
    private final FileStorageStrategy strategy;

    /** 注入当前启用的文件存储策略。 */
    public FileStorageServiceImpl(FileStorageStrategy strategy) {
        this.strategy = strategy;
    }

    /** 获取当前存储目标的稳定快照。 */
    @Override
    public ObjectStorage snapshot() {
        // Keep multi-step operations on one MinIO client and bucket across a refresh.
        return strategy instanceof ScopedObject scoped ? (ObjectStorage) scoped.getTargetObject() : strategy;
    }

    @Override
    public void put(String key, InputStream stream, long size, String contentType) throws Exception {
        strategy.put(key, stream, size, contentType);
    }

    @Override
    public Metadata stat(String key) throws Exception {
        return strategy.stat(key);
    }

    @Override
    public InputStream open(String key, ByteRange range) throws Exception {
        return strategy.open(key, range);
    }

    @Override
    public void delete(String key) throws Exception {
        strategy.delete(key);
    }
}
