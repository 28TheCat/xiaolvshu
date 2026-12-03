package com.xiaohongshu.operationlog.config;

import com.xiaohongshu.operationlog.aspect.ApiOperationLogAspect;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * API 操作日志自动配置类，负责向 Spring 容器自动装配 {@link ApiOperationLogAspect} 切面。
 */
@AutoConfiguration
public class ApiOperationLogAutoConfiguration {
    /**
     * 注册默认的 API 操作日志切面 Bean；当容器中已存在自定义同类 Bean 时跳过装配。
     *
     * @return API 操作日志切面实例
     */
    @Bean
    @ConditionalOnMissingBean
    public ApiOperationLogAspect apiOperationLogAspect(ObjectMapper objectMapper) {
        return new ApiOperationLogAspect(objectMapper);
    }
}
