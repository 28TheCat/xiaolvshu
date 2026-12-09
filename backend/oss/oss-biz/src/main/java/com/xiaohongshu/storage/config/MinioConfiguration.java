package com.xiaohongshu.storage.config;

import io.minio.MinioClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

/** 根据存储类型装配 MinIO 客户端及配置属性。 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "storage.type", havingValue = "minio")
@EnableConfigurationProperties(MinioProperties.class)
public class MinioConfiguration {

    /** 校验 MinIO 连接配置并创建客户端 Bean。 */
    @Bean
    @RefreshScope
    MinioClient minioClient(MinioProperties properties) {
        Assert.hasText(properties.getEndpoint(), "MINIO_ENDPOINT must be configured");
        Assert.hasText(properties.getAccessKey(), "MINIO_ROOT_USER must be configured");
        Assert.hasText(properties.getSecretKey(), "MINIO_ROOT_PASSWORD must be configured");
        Assert.hasText(properties.getBucket(), "MINIO_BUCKET must be configured");
        return MinioClient.builder()
                .endpoint(properties.getEndpoint())
                .credentials(properties.getAccessKey(), properties.getSecretKey())
                .build();
    }
}
