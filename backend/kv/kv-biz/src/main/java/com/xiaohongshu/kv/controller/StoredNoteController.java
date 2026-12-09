package com.xiaohongshu.kv.controller;

import com.xiaohongshu.kv.api.StoredNoteOperations;
import com.xiaohongshu.kv.service.StoredNoteService;
import java.util.UUID;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StoredNoteController implements StoredNoteOperations {
    private final StoredNoteService notes;

    public StoredNoteController(StoredNoteService notes) {
        this.notes = notes;
    }

    @Override
    public StoredNote create(long ownerId, UUID id, NoteContent request) {
        return notes.create(ownerId, id, request.content());
    }

    @Override
    public StoredNote find(long ownerId, UUID id) {
        return notes.find(ownerId, id);
    }

    @Override
    public StoredNote update(long ownerId, UUID id, NoteContent request) {
        return notes.update(ownerId, id, request.content());
    }

    @Override
    public void delete(long ownerId, UUID id) {
        notes.delete(ownerId, id);
    }
}
