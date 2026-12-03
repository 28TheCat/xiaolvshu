package com.xiaohongshu.storage.factory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.springframework.stereotype.Component;

@Component
public class FileProcessingStrategyFactory {
    private final Map<String, FileProcessingStrategy> strategies;

    public FileProcessingStrategyFactory(List<FileProcessingStrategy> availableStrategies) {
        Map<String, FileProcessingStrategy> registered = new HashMap<>();
        for (FileProcessingStrategy strategy : availableStrategies) {
            String type = strategy.type();
            if (type == null || type.isBlank()) {
                throw new IllegalStateException("File processing strategy must declare a type");
            }
            if (registered.putIfAbsent(type, strategy) != null) {
                throw new IllegalStateException("Duplicate file processing strategy: " + type);
            }
        }
        strategies = Map.copyOf(registered);
    }

    public FileProcessingStrategy getStrategy(String type) {
        FileProcessingStrategy strategy = strategies.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("Unknown file processing strategy: " + type);
        }
        return strategy;
    }
}
