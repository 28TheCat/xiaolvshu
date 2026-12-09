package com.xiaohongshu.note.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.model.vo.UpdateNoteVisibleOnlyMeReqVO;
import com.xiaohongshu.note.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 笔记可见性设置接口。 */
@RestController
public class NoteVisibilityController {
    private final NoteService notes;

    public NoteVisibilityController(NoteService notes) {
        this.notes = notes;
    }

    /** 将当前用户拥有的笔记设置为仅自己可见。 */
    @PostMapping("/visible/onlyme")
    public Response<Void> visibleOnlyMe(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @Valid @RequestBody UpdateNoteVisibleOnlyMeReqVO request) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        notes.visibleOnlyMe(userId, request);
        return Response.success();
    }
}
