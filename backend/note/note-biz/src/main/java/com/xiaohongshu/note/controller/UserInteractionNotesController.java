package com.xiaohongshu.note.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.api.PagedItems;
import com.xiaohongshu.note.api.UserInteractionNoteView;
import com.xiaohongshu.note.service.NoteService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

/** Paginated note cards for user like and collection tabs. */
@RestController
@RequestMapping("/users/{userId}")
@Validated
public class UserInteractionNotesController {
    private final NoteService notes;

    public UserInteractionNotesController(NoteService notes) {
        this.notes = notes;
    }

    @GetMapping("/likes")
    public Response<PagedItems<UserInteractionNoteView>> likes(
            @PathVariable long userId,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long currentUserId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit) {
        requireAuthenticated(currentUserId);
        if (currentUserId.longValue() != userId) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return Response.success(notes.findUserInteractionNotes(userId, false, page, limit));
    }

    @GetMapping("/collections")
    public Response<PagedItems<UserInteractionNoteView>> collections(
            @PathVariable long userId,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long currentUserId,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit) {
        requireAuthenticated(currentUserId);
        return Response.success(notes.findUserInteractionNotes(userId, true, page, limit));
    }

    private static void requireAuthenticated(Long userId) {
        if (userId == null || userId <= 0) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
}
