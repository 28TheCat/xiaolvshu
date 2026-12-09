package com.xiaohongshu.kv.service;

import com.xiaohongshu.kv.domain.model.KvEntry;
import java.util.Optional;

/** KV 条目业务接口。 */
public interface KvEntryService {
    Optional<KvEntry> find(String key);

    KvEntry put(String key, String value);

    void delete(String key);
}
