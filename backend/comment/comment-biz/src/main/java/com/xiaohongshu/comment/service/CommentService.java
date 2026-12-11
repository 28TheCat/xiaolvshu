package com.xiaohongshu.comment.service;

import com.xiaohongshu.comment.api.PublishCommentRequest;
import com.xiaohongshu.comment.api.ReplyCommentRequest;
import com.xiaohongshu.comment.model.vo.FindChildCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.FindChildCommentPageListReqVO;
import com.xiaohongshu.comment.model.vo.FindCommentPageListReqVO;
import com.xiaohongshu.comment.model.vo.FindCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.DeleteCommentReqVO;
import com.xiaohongshu.comment.model.vo.EditCommentReqVO;
import com.xiaohongshu.comment.model.vo.TopCommentReqVO;
import com.xiaohongshu.common.response.PageResponse;
import java.util.List;

/** 评论业务接口。 */
public interface CommentService {

    /** 发布评论。 */
    void publishComment(PublishCommentRequest request);

    /** 回复指定评论。 */
    void replyComment(ReplyCommentRequest request);

    /** 编辑当前用户自己的评论。 */
    void editComment(EditCommentReqVO request);

    /** 由笔记作者置顶或取消置顶一级评论。 */
    void topComment(TopCommentReqVO request);

    /** 为指定评论添加当前用户的点赞。 */
    void likeComment(long commentId);

    /** 取消当前用户对指定评论的点赞。 */
    void unlikeComment(long commentId);

    /** 删除当前用户自己的评论。 */
    void deleteComment(DeleteCommentReqVO request);

    /** 删除指定评论的进程内详情缓存。 */
    void deleteCommentLocalCache(Long commentId);

    /** 分页查询一级评论下的二级评论。 */
    PageResponse<FindChildCommentItemRspVO> findChildCommentPageList(
            FindChildCommentPageListReqVO request, String authorization);

    /** 分页查询笔记下的一级评论。 */
    PageResponse<FindCommentItemRspVO> findCommentPageList(FindCommentPageListReqVO request, String authorization);
}
