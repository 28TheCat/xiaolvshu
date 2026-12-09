package com.xiaohongshu.comment.controller;

import com.xiaohongshu.comment.api.PublishCommentRequest;
import com.xiaohongshu.comment.service.CommentService;
import com.xiaohongshu.common.Response;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 评论接口。 */
@RestController
@RequestMapping("/comment")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /** 发布评论。 */
    @PostMapping("/publish")
    public Response<Void> publishComment(@Valid @RequestBody PublishCommentRequest request) {
        commentService.publishComment(request);
        return Response.success();
    }
}
