package com.xiaohongshu.storage.model;

import java.io.InputStream;

/** 对象存储操作抽象，屏蔽具体云存储供应商差异。 */
public interface ObjectStorage {
    /** 固定当前存储客户端实例，用于保证多步操作使用一致的配置快照。 */
    default ObjectStorage snapshot() {
        return this;
    }

    /** 上传对象流及其元数据。 */
    void put(String key, InputStream stream, long size, String contentType) throws Exception;

    /** 查询对象大小及媒体类型。 */
    Metadata stat(String key) throws Exception;

    /** 打开对象流，可选读取指定字节区间。 */
    InputStream open(String key, ByteRange range) throws Exception;

    /** 删除指定对象。 */
    void delete(String key) throws Exception;

    /** 对象的存储元数据。 */
    record Metadata(long size, String contentType) {}

    /** 闭区间字节范围，起止位置均包含在范围内。 */
    record ByteRange(long start, long end) {
        /** 返回该范围包含的字节数。 */
        public long length() {
            return end - start + 1;
        }
    }
}
