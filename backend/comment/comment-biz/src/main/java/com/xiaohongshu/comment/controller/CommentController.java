package com.xiaohongshu.comment.controller;

import com.xiaohongshu.comment.api.PublishCommentRequest;
import com.xiaohongshu.comment.api.ReplyCommentRequest;
import com.xiaohongshu.comment.service.CommentService;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.response.PageResponse;
import com.xiaohongshu.comment.model.vo.FindChildCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.FindChildCommentPageListReqVO;
import com.xiaohongshu.comment.model.vo.FindCommentPageListReqVO;
import com.xiaohongshu.comment.model.vo.FindCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.CommentLikeReqVO;
import com.xiaohongshu.comment.model.vo.DeleteCommentReqVO;
import com.xiaohongshu.comment.model.vo.EditCommentReqVO;
import com.xiaohongshu.comment.model.vo.TopCommentReqVO;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评论业务 REST 控制器。
 *
 * <p>对外提供评论发布、一级/二级评论分页查询、评论点赞/取消点赞以及删除评论等 HTTP 接口。
 */
@RestController
@RequestMapping("/comment")
public class CommentController {

    private final CommentService commentService;

    /**
     * 构造评论控制器。
     *
     * @param commentService 评论业务服务
     */
    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /**
     * 发布评论。
     *
     * @param request 评论发布请求体
     * @return 统一成功响应
     */
    @PostMapping("/publish")
    public Response<Void> publishComment(@Valid @RequestBody PublishCommentRequest request) {
        commentService.publishComment(request);
        return Response.success();
    }

    /** 回复评论。 */
    @PostMapping("/reply")
    public Response<Void> replyComment(@Valid @RequestBody ReplyCommentRequest request) {
        commentService.replyComment(request);
        return Response.success();
    }

    /** 编辑当前用户自己的评论。 */
    @PostMapping("/edit")
    public Response<Void> editComment(@Valid @RequestBody EditCommentReqVO request) {
        commentService.editComment(request);
        return Response.success();
    }

    /** 笔记作者置顶或取消置顶一级评论。 */
    @PostMapping("/top")
    public Response<Void> topComment(@Valid @RequestBody TopCommentReqVO request) {
        commentService.topComment(request);
        return Response.success();
    }

    /**
     * 分页查询指定一级评论下的二级评论列表。
     *
     * @param request       二级评论分页查询参数
     * @param authorization 请求头中的认证令牌
     * @return 二级评论分页响应
     */
    @PostMapping("/child/list")
    public PageResponse<FindChildCommentItemRspVO> findChildCommentPageList(
            @Validated @RequestBody FindChildCommentPageListReqVO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return commentService.findChildCommentPageList(request, authorization);
    }

    /**
     * 分页查询笔记的一级评论列表，并批量带出每条一级评论最早的一条回复。
     *
     * @param request       一级评论分页查询参数
     * @param authorization 请求头中的认证令牌
     * @return 一级评论分页响应
     */
    @PostMapping("/list")
    public PageResponse<FindCommentItemRspVO> findCommentPageList(
            @Validated @RequestBody FindCommentPageListReqVO request,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        return commentService.findCommentPageList(request, authorization);
    }

    /**
     * 为指定评论添加当前用户的点赞。
     *
     * @param request 评论点赞请求体（包含目标评论 ID）
     * @return 统一成功响应
     */
    @PostMapping("/like")
    public Response<Void> likeComment(@Validated @RequestBody CommentLikeReqVO request) {
        commentService.likeComment(request.commentId());
        return Response.success();
    }

    /**
     * 取消当前用户对指定评论的点赞。
     *
     * @param request 评论取消点赞请求体（包含目标评论 ID）
     * @return 统一成功响应
     */
    @PostMapping("/unlike")
    public Response<Void> unlikeComment(@Validated @RequestBody CommentLikeReqVO request) {
        commentService.unlikeComment(request.commentId());
        return Response.success();
    }

    /**
     * 删除当前用户自己的评论。
     *
     * @param request 删除评论请求体
     * @return 统一成功响应
     */
    @PostMapping("/delete")
    public Response<Void> deleteComment(@Validated @RequestBody DeleteCommentReqVO request) {
        commentService.deleteComment(request);
        return Response.success();
    }

}
