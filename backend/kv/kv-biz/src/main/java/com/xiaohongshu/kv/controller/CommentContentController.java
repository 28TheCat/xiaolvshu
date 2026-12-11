package com.xiaohongshu.kv.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.dto.req.BatchAddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchFindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteCommentContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import com.xiaohongshu.kv.service.NoteContentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/kv/comment/content")
public class CommentContentController {

    private final NoteContentService noteContentService;

    public CommentContentController(NoteContentService noteContentService) {
        this.noteContentService = noteContentService;
    }

    @PostMapping("/batchAdd")
    public Response<Void> batchAdd(@Valid @RequestBody BatchAddCommentContentReqDTO request) {
        return noteContentService.batchAddCommentContent(request.comments());
    }

    @PostMapping("/batchFind")
    public Response<List<FindCommentContentRspDTO>> batchFind(
            @Valid @RequestBody BatchFindCommentContentReqDTO request) {
        return noteContentService.batchFindCommentContent(request);
    }

    @PostMapping("/delete")
    public Response<Void> delete(@Valid @RequestBody DeleteCommentContentReqDTO request) {
        return noteContentService.deleteCommentContent(request);
    }
}
