package com.xiaohongshu.storage.strategy;

import com.xiaohongshu.storage.model.ObjectStorage;

/**
 * 对象存储供应商策略接口。
 *
 * <p>扩展 {@link ObjectStorage} 能力，通过 {@link #provider()} 标识具体的云存储实现（如 MinIO、阿里云 OSS）。
 */
public interface FileStorageStrategy extends ObjectStorage {

    /**
     * 返回当前策略对应的存储供应商标识。
     *
     * @return 存储供应商名称（例如 {@code "minio"}、{@code "aliyun"}）
     */
    String provider();
}
