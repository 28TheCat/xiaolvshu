package com.xiaohongshu.storage.factory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.xiaohongshu.storage.strategy.FileStorageStrategy;
import org.springframework.stereotype.Component;

@Component
public class FileStorageStrategyFactory {
    private final Map<String, FileStorageStrategy> strategies;

    public FileStorageStrategyFactory(List<FileStorageStrategy> availableStrategies) {
        Map<String, FileStorageStrategy> registered = new HashMap<>();
        for (FileStorageStrategy strategy : availableStrategies) {
            String provider = strategy.provider();
            if (provider == null || provider.isBlank()) {
                throw new IllegalStateException("File storage strategy must declare a provider");
            }
            if (registered.putIfAbsent(provider, strategy) != null) {
                throw new IllegalStateException("Duplicate file storage provider: " + provider);
            }
        }
        this.strategies = Map.copyOf(registered);
    }

    public FileStorageStrategy getStrategy(String provider) {
        FileStorageStrategy strategy = strategies.get(provider);
        if (strategy == null) {
            throw new IllegalArgumentException("Unknown file storage provider: " + provider);
        }
        return strategy;
    }
}
