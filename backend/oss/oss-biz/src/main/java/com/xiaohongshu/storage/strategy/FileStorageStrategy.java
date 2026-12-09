package com.xiaohongshu.storage.strategy;

import com.xiaohongshu.storage.ObjectStorage;

/** 对象存储供应商策略接口。 */
public interface FileStorageStrategy extends ObjectStorage {
    /** 返回当前策略对应的存储供应商标识。 */
    String provider();
}
