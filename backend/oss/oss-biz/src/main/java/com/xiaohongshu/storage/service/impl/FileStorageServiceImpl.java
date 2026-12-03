package com.xiaohongshu.storage.service.impl;

import com.xiaohongshu.storage.ObjectStorage;
import com.xiaohongshu.storage.factory.FileStorageStrategyFactory;
import com.xiaohongshu.storage.service.FileStorageService;
import com.xiaohongshu.storage.strategy.FileStorageStrategy;
import java.io.InputStream;
import org.springframework.aop.scope.ScopedObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Service
@Primary
public class FileStorageServiceImpl implements FileStorageService {
    private final FileStorageStrategy strategy;

    public FileStorageServiceImpl(
            FileStorageStrategyFactory factory,
            @Value("${storage.provider}") String provider) {
        this.strategy = factory.getStrategy(provider);
    }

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