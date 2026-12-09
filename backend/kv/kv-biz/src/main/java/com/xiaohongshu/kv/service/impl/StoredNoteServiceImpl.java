package com.xiaohongshu.kv.service.impl;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.SimpleStatement;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.kv.api.StoredNoteOperations.StoredNote;
import com.xiaohongshu.kv.enums.ResponseCodeEnum;
import java.util.UUID;
import org.springframework.stereotype.Service;
import com.xiaohongshu.kv.service.StoredNoteService;

@Service
public class StoredNoteServiceImpl implements StoredNoteService {
    private final CqlSession session;

    public StoredNoteServiceImpl(CqlSession session) {
        this.session = session;
    }

    @Override
    public StoredNote create(long ownerId, UUID id, String content) {
        var insert = SimpleStatement.newInstance(
                "INSERT INTO stored_note (owner_id, id, content) VALUES (?, ?, ?)",
                ownerId, id, content);
        session.execute(insert);
        return new StoredNote(id, content);
    }

    @Override
    public StoredNote find(long ownerId, UUID id) {
        var select = SimpleStatement.newInstance(
                "SELECT content FROM stored_note WHERE owner_id = ? AND id = ?", ownerId, id);
        var row = session.execute(select).one();
        if (row == null) {
            throw new BizException(ResponseCodeEnum.NOTE_CONTENT_NOT_FOUND);
        }
        return new StoredNote(id, row.getString("content"));
    }

    @Override
    public StoredNote update(long ownerId, UUID id, String content) {
        var update = SimpleStatement.newInstance(
                "UPDATE stored_note SET content = ? WHERE owner_id = ? AND id = ? IF EXISTS",
                content, ownerId, id);
        requireExisting(update);
        return new StoredNote(id, content);
    }

    @Override
    public void delete(long ownerId, UUID id) {
        requireExisting(SimpleStatement.newInstance(
                "DELETE FROM stored_note WHERE owner_id = ? AND id = ? IF EXISTS", ownerId, id));
    }

    private void requireExisting(SimpleStatement statement) {
        if (!session.execute(statement).wasApplied()) {
            throw new BizException(ResponseCodeEnum.NOTE_CONTENT_NOT_FOUND);
        }
    }
}
