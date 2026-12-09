package com.xiaohongshu.storage.factory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

/** 根据类型标识注册和查找文件处理策略。 */
@Component
@RefreshScope
public class FileProcessingStrategyFactory {
    private final Map<String, FileProcessingStrategy> strategies;

    /** 注册可用策略，并拒绝空类型或重复类型。 */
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

    /** 根据类型取得处理策略；类型未注册时抛出异常。 */
    @RefreshScope
    public FileProcessingStrategy getStrategy(String type) {
        FileProcessingStrategy strategy = strategies.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("Unknown file processing strategy: " + type);
        }
        return strategy;
    }
}
