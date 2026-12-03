package com.xiaohongshu.storage.strategy.impl;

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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Component
@RefreshScope
@ConditionalOnProperty(name = "storage.provider", havingValue = "minio", matchIfMissing = true)
class MinioFileStrategy implements FileStorageStrategy {
    private static final Logger log = LoggerFactory.getLogger(MinioFileStrategy.class);
    private final MinioClient client;
    private final String bucket;

    MinioFileStrategy(@Value("${minio.endpoint}") String endpoint,
                 @Value("${minio.access-key}") String accessKey,
                 @Value("${minio.secret-key}") String secretKey,
                 @Value("${minio.bucket}") String bucket) {
        this.client = MinioClient.builder().endpoint(endpoint).credentials(accessKey, secretKey).build();
        this.bucket = bucket;
    }

    @PostConstruct
    void initializeBucket() throws Exception {
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            try {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            } catch (ErrorResponseException exception) {
                if (!"BucketAlreadyOwnedByYou".equals(exception.errorResponse().code())) {
                    throw exception;
                }
            }
        }
    }

    @Override
    public String provider() {
        return "minio";
    }

    @Override
    public void put(String key, InputStream stream, long size, String contentType) throws Exception {
        log.info("## 上传文件至 Minio ...");
        client.putObject(PutObjectArgs.builder().bucket(bucket).object(key)
                .stream(stream, size, -1).contentType(contentType).build());
    }

    @Override
    public Metadata stat(String key) throws Exception {
        var stat = client.statObject(StatObjectArgs.builder().bucket(bucket).object(key).build());
        return new Metadata(stat.size(), stat.contentType());
    }

    @Override
    public InputStream open(String key, ByteRange range) throws Exception {
        var request = GetObjectArgs.builder().bucket(bucket).object(key);
        if (range != null) {
            request.offset(range.start()).length(range.length());
        }
        return client.getObject(request.build());
    }

    @Override
    public void delete(String key) throws Exception {
        client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
    }
}
