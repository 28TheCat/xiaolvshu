package com.xiaohongshu.kv.service;

import com.xiaohongshu.kv.api.StoredNoteOperations.StoredNote;
import java.util.UUID;

/** 已存笔记内容业务接口。 */
public interface StoredNoteService {
    StoredNote create(long ownerId, UUID id, String content);

    StoredNote find(long ownerId, UUID id);

    StoredNote update(long ownerId, UUID id, String content);

    void delete(long ownerId, UUID id);
}
