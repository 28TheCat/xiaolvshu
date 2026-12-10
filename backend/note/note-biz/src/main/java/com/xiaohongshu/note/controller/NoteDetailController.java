package com.xiaohongshu.note.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.note.model.vo.FindNoteDetailReqVO;
import com.xiaohongshu.note.model.vo.FindNoteDetailRspVO;
import com.xiaohongshu.note.model.vo.UnlikeNoteReqVO;
import com.xiaohongshu.note.model.vo.LikeNoteReqVO;
import com.xiaohongshu.note.model.vo.UpdateNoteReqVO;
import com.xiaohongshu.note.model.vo.TopNoteReqVO;
import com.xiaohongshu.note.model.vo.DeleteNoteReqVO;
import com.xiaohongshu.note.service.NoteService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 笔记详情查询接口。 */
@RestController
@RequestMapping("/note")
public class NoteDetailController {
    private final NoteService notes;

    public NoteDetailController(NoteService notes) {
        this.notes = notes;
    }

    @PostMapping("/detail")
    public Response<FindNoteDetailRspVO> detail(
            @Valid @RequestBody FindNoteDetailReqVO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        return Response.success(notes.findDetail(request.getId(), userId, authorization));
    }

    /** 更新当前用户拥有的笔记内容、媒体和话题信息。 */
    @PostMapping("/update")
    public Response<?> updateNote(
            @Validated @RequestBody UpdateNoteReqVO updateNoteReqVO,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        if (userId == null || userId <= 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED);
        }
        notes.updateNote(userId, updateNoteReqVO);
        return Response.success();
    }

    /** 置顶或取消置顶当前用户拥有的笔记。 */
    @PostMapping("/top")
    public Response<?> topNote(
            @Valid @RequestBody TopNoteReqVO request,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        if (userId == null || userId <= 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED);
        }
        notes.topNote(userId, request);
        return Response.success();
    }

    /** 删除当前用户拥有的笔记及其正文。 */
    @PostMapping("/delete")
    public Response<?> deleteNote(
            @Valid @RequestBody DeleteNoteReqVO deleteNoteReqVO,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        if (userId == null || userId <= 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED);
        }
        notes.deleteNote(userId, deleteNoteReqVO.getId());
        return Response.success();
    }

    /** 为指定笔记添加当前用户的点赞。 */
    @PostMapping("/like")
    public Response<?> likeNote(
            @Valid @RequestBody LikeNoteReqVO request,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        if (userId == null || userId <= 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED);
        }
        notes.likeNote(userId, request.getId());
        return Response.success();
    }

    /** 取消当前用户对指定笔记的点赞。 */
    @PostMapping("/unlike")
    public Response<?> unlikeNote(
            @Valid @RequestBody UnlikeNoteReqVO request,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        if (userId == null || userId <= 0) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED);
        }
        notes.unlikeNote(userId, request.getId());
        return Response.success();
    }
}
