package com.xiaohongshu.storage.factory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.xiaohongshu.storage.strategy.FileProcessingStrategy;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

/**
 * 文件处理策略工厂。
 *
 * <p>在启动阶段收集所有 {@link FileProcessingStrategy} 实现并按类型标识建立不可变映射，
 * 支持通过 {@link RefreshScope} 配合配置中心动态刷新。
 */
@Component
@RefreshScope
public class FileProcessingStrategyFactory {
    private final Map<String, FileProcessingStrategy> strategies;

    /**
     * 构造策略工厂并校验所有已注册策略的类型唯一性。
     *
     * @param availableStrategies Spring 容器中可用的文件处理策略列表
     * @throws IllegalStateException 当存在空类型标识或重复类型标识时抛出
     */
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

    /**
     * 根据文件类型标识获取对应的处理策略。
     *
     * @param type 文件处理类型标识（如 {@code "image"}、{@code "video"}）
     * @return 匹配的文件处理策略实例
     * @throws IllegalArgumentException 当指定类型未注册任何策略时抛出
     */
    @RefreshScope
    public FileProcessingStrategy getStrategy(String type) {
        FileProcessingStrategy strategy = strategies.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("Unknown file processing strategy: " + type);
        }
        return strategy;
    }
}
