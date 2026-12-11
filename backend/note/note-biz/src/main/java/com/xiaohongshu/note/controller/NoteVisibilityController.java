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

/**
 * 笔记可见性设置 REST 控制器。
 *
 * <p>提供笔记权限范围（如仅自己可见）的切换接口。
 */
@RestController
public class NoteVisibilityController {
    private final NoteService notes;

    /**
     * 构造笔记可见性控制器。
     *
     * @param notes 笔记业务服务
     */
    public NoteVisibilityController(NoteService notes) {
        this.notes = notes;
    }

    /**
     * 将当前用户拥有的笔记设置为仅自己可见，并触发相关缓存失效。
     *
     * @param userId  当前登录用户 ID
     * @param request 可见性变更请求体
     * @return 统一成功响应
     * @throws ResponseStatusException 当用户未登录或 ID 非法时抛出 401
     */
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
