package com.xiaohongshu.comment.controller;

import com.xiaohongshu.comment.api.PublishCommentRequest;
import com.xiaohongshu.comment.service.CommentService;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.response.PageResponse;
import com.xiaohongshu.comment.model.vo.FindChildCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.FindChildCommentPageListReqVO;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestHeader;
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

    /** 分页查询二级评论。 */
    @PostMapping("/child/list")
    public PageResponse<FindChildCommentItemRspVO> findChildCommentPageList(
            @Validated @RequestBody FindChildCommentPageListReqVO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return commentService.findChildCommentPageList(request, authorization);
    }
}
