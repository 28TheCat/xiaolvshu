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
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

/** 基于阿里云 OSS SDK 实现对象读写操作。 */
@Component
@RefreshScope
@ConditionalOnProperty(name = "storage.type", havingValue = "aliyun")
class AliyunOSSFileStrategy implements FileStorageStrategy {
    private static final Logger log = LoggerFactory.getLogger(AliyunOSSFileStrategy.class);
    private final OSS client;
    private final String bucket;

    /** 使用运行环境凭据创建 OSS 客户端并绑定目标存储桶。 */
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

    /** 返回阿里云 OSS 供应商标识。 */
    @Override
    public String provider() {
        return "aliyun";
    }

    /** 上传对象并设置内容长度和 MIME 类型。 */
    @Override
    public void put(String key, InputStream stream, long size, String contentType) {
        log.info("## 上传文件至 Aliyun OSS ...");
        var metadata = new ObjectMetadata();
        metadata.setContentLength(size);
        metadata.setContentType(contentType);
        client.putObject(bucket, key, stream, metadata);
    }

    /** 查询对象大小和 MIME 类型。 */
    @Override
    public Metadata stat(String key) {
        var metadata = client.getObjectMetadata(bucket, key);
        return new Metadata(metadata.getContentLength(), metadata.getContentType());
    }

    /** 打开对象流，可选设置闭区间字节范围。 */
    @Override
    public InputStream open(String key, ByteRange range) {
        var request = new GetObjectRequest(bucket, key);
        if (range != null) {
            request.setRange(range.start(), range.end());
        }
        return client.getObject(request).getObjectContent();
    }

    /** 删除指定对象。 */
    @Override
    public void delete(String key) {
        client.deleteObject(bucket, key);
    }

    /** 关闭 OSS 客户端并释放网络资源。 */
    @PreDestroy
    void shutdown() {
        client.shutdown();
    }
}
