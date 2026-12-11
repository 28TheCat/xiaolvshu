package com.xiaohongshu.note.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.service.NoteService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Idempotent collection endpoints used by the post UI. */
@RestController
@RequestMapping("/posts")
public class NoteCollectionController {
    private final NoteService notes;

    public NoteCollectionController(NoteService notes) {
        this.notes = notes;
    }

    @PostMapping("/{noteId}/collect")
    public Response<?> collect(
            @PathVariable long noteId,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        requireUser(userId, noteId);
        return Response.success(notes.collectNote(userId, noteId));
    }

    @DeleteMapping("/{noteId}/collect")
    public Response<?> uncollect(
            @PathVariable long noteId,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        requireUser(userId, noteId);
        return Response.success(notes.uncollectNote(userId, noteId));
    }

    private static void requireUser(Long userId, long noteId) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (noteId <= 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
}
