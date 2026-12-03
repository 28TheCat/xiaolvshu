package com.xiaohongshu.storage.strategy.impl;

import com.aliyun.oss.ClientBuilderConfiguration;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.CredentialsProviderFactory;
import com.aliyun.oss.common.comm.SignVersion;
import com.aliyun.oss.model.GetObjectRequest;
import com.aliyun.oss.model.ObjectMetadata;
import com.aliyuncs.exceptions.ClientException;
import com.xiaohongshu.storage.strategy.FileStorageStrategy;
import jakarta.annotation.PreDestroy;
import java.io.InputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

@Component
@ConditionalOnProperty(name = "storage.provider", havingValue = "aliyun")
class AliyunOSSFileStrategy implements FileStorageStrategy {
    private static final Logger log = LoggerFactory.getLogger(AliyunOSSFileStrategy.class);
    private final OSS client;
    private final String bucket;

    AliyunOSSFileStrategy(@Value("${storage.aliyun.endpoint}") String endpoint,
                          @Value("${storage.aliyun.region}") String region,
                          @Value("${storage.aliyun.bucket}") String bucket) throws ClientException {
        Assert.hasText(endpoint, "OSS_ENDPOINT must be configured");
        Assert.hasText(region, "OSS_REGION must be configured");
        Assert.hasText(bucket, "OSS_BUCKET must be configured");
        var configuration = new ClientBuilderConfiguration();
        configuration.setSignatureVersion(SignVersion.V4);
        this.client = OSSClientBuilder.create().endpoint(endpoint).region(region)
                .credentialsProvider(CredentialsProviderFactory.newEnvironmentVariableCredentialsProvider())
                .clientConfiguration(configuration).build();
        this.bucket = bucket;
    }

    @Override
    public String provider() {
        return "aliyun";
    }

    @Override
    public void put(String key, InputStream stream, long size, String contentType) {
        log.info("## 上传文件至 Aliyun OSS ...");
        var metadata = new ObjectMetadata();
        metadata.setContentLength(size);
        metadata.setContentType(contentType);
        client.putObject(bucket, key, stream, metadata);
    }

    @Override
    public Metadata stat(String key) {
        var metadata = client.getObjectMetadata(bucket, key);
        return new Metadata(metadata.getContentLength(), metadata.getContentType());
    }

    @Override
    public InputStream open(String key, ByteRange range) {
        var request = new GetObjectRequest(bucket, key);
        if (range != null) {
            request.setRange(range.start(), range.end());
        }
        return client.getObject(request).getObjectContent();
    }

    @Override
    public void delete(String key) {
        client.deleteObject(bucket, key);
    }

    @PreDestroy
    void shutdown() {
        client.shutdown();
    }
}
