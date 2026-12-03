package com.xiaohongshu.storage;

import java.io.InputStream;

public interface ObjectStorage {
    default ObjectStorage snapshot() {
        return this;
    }

    void put(String key, InputStream stream, long size, String contentType) throws Exception;

    Metadata stat(String key) throws Exception;

    InputStream open(String key, ByteRange range) throws Exception;

    void delete(String key) throws Exception;

    record Metadata(long size, String contentType) {}

    record ByteRange(long start, long end) {
        public long length() {
            return end - start + 1;
        }
    }
}
