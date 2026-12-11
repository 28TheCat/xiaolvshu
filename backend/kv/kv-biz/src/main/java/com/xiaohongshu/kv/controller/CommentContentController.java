package com.xiaohongshu.kv.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.dto.req.BatchAddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchFindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.DeleteCommentContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import com.xiaohongshu.kv.service.CommentContentService;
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
    private final CommentContentService commentContentService;

    public CommentContentController(NoteContentService noteContentService, CommentContentService commentContentService) {
        this.noteContentService = noteContentService;
        this.commentContentService = commentContentService;
    }

    @PostMapping("/batchAdd")
    public Response<Void> batchAdd(@Valid @RequestBody BatchAddCommentContentReqDTO request) {
        return commentContentService.batchAddCommentContent(request.comments());
    }

    @PostMapping("/batchFind")
    public Response<List<FindCommentContentRspDTO>> batchFind(
            @Valid @RequestBody BatchFindCommentContentReqDTO request) {
        return commentContentService.batchFindCommentContent(request);
    }

    @PostMapping("/delete")
    public Response<Void> delete(@Valid @RequestBody DeleteCommentContentReqDTO request) {
        return noteContentService.deleteCommentContent(request);
    }
}
