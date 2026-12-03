package com.xiaohongshu.storage.strategy;

import com.xiaohongshu.storage.ObjectStorage;

public interface FileStorageStrategy extends ObjectStorage {
    String provider();
}
