package com.xiaohongshu.storage.strategy.impl;

import com.xiaohongshu.storage.config.MinioProperties;
import com.xiaohongshu.storage.strategy.FileStorageStrategy;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

/** 基于 MinIO Java SDK 实现对象存储操作。 */
@Component
@RefreshScope
@ConditionalOnProperty(name = "storage.type", havingValue = "minio")
class MinioFileStrategy implements FileStorageStrategy {
    private static final Logger log = LoggerFactory.getLogger(MinioFileStrategy.class);
    private final MinioClient client;
    private final String bucket;

    /** 注入 MinIO 客户端及存储桶配置。 */
    MinioFileStrategy(MinioClient client, MinioProperties properties) {
        Assert.hasText(properties.getBucket(), "MINIO_BUCKET must be configured");
        this.client = client;
        this.bucket = properties.getBucket();
    }

    /** 确保存储桶存在，并兼容并发实例同时创建存储桶。 */
    @PostConstruct
    void initializeBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            try {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            } catch (ErrorResponseException exception) {
                if (exception.errorResponse() == null
                        || !"BucketAlreadyOwnedByYou".equals(exception.errorResponse().code())) {
                    throw exception;
                }
                log.info("MinIO bucket '{}' was created concurrently", bucket);
            }
        }
    }

    /** 返回 MinIO 供应商标识。 */
    @Override
    public String provider() {
        return "minio";
    }

    /** 上传对象并设置其 MIME 类型。 */
    @Override
    public void put(String key, InputStream stream, long size, String contentType) throws Exception {
        Assert.hasText(key, "Object key must not be blank");
        Assert.notNull(stream, "Object stream must not be null");
        Assert.isTrue(size >= 0, "Object size must not be negative");
        log.info("## 上传文件至 Minio ...");
        client.putObject(PutObjectArgs.builder().bucket(bucket).object(key)
                .stream(stream, size, -1)
                .contentType(contentType == null || contentType.isBlank()
                        ? "application/octet-stream" : contentType)
                .build());
    }

    /** 查询对象大小和 MIME 类型。 */
    @Override
    public Metadata stat(String key) throws Exception {
        Assert.hasText(key, "Object key must not be blank");
        var stat = client.statObject(StatObjectArgs.builder().bucket(bucket).object(key).build());
        return new Metadata(stat.size(), stat.contentType());
    }

    /** 打开对象流，可选按字节范围读取。 */
    @Override
    public InputStream open(String key, ByteRange range) throws Exception {
        Assert.hasText(key, "Object key must not be blank");
        if (range != null) {
            Assert.isTrue(range.start() >= 0 && range.end() >= range.start(), "Invalid byte range");
        }
        var request = GetObjectArgs.builder().bucket(bucket).object(key);
        if (range != null) {
            request.offset(range.start()).length(range.length());
        }
        return client.getObject(request.build());
    }

    /** 删除指定对象。 */
    @Override
    public void delete(String key) throws Exception {
        Assert.hasText(key, "Object key must not be blank");
        client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
    }
}
