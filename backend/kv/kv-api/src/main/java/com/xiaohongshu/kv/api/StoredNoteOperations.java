package com.xiaohongshu.kv.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

public interface StoredNoteOperations {
    String PATH = "/internal/kv/notes/{ownerId}/{id}";

    @PostMapping(PATH)
    StoredNote create(@PathVariable("ownerId") long ownerId, @PathVariable("id") UUID id,
            @Valid @RequestBody NoteContent request);

    @GetMapping(PATH)
    StoredNote find(@PathVariable("ownerId") long ownerId, @PathVariable("id") UUID id);

    @PutMapping(PATH)
    StoredNote update(@PathVariable("ownerId") long ownerId, @PathVariable("id") UUID id,
            @Valid @RequestBody NoteContent request);

    @DeleteMapping(PATH)
    void delete(@PathVariable("ownerId") long ownerId, @PathVariable("id") UUID id);

    record NoteContent(@NotBlank(message = "笔记正文不能为空") String content) {}

    record StoredNote(UUID id, String content) {}
}
