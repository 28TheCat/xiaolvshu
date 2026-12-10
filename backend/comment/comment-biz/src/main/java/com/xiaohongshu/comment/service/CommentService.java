package com.xiaohongshu.comment.service;

import com.xiaohongshu.comment.api.PublishCommentRequest;
import com.xiaohongshu.comment.model.vo.FindChildCommentItemRspVO;
import com.xiaohongshu.comment.model.vo.FindChildCommentPageListReqVO;
import com.xiaohongshu.common.response.PageResponse;
import java.util.List;

/** 评论业务接口。 */
public interface CommentService {

    /** 发布评论。 */
    void publishComment(PublishCommentRequest request);

    /** 分页查询一级评论下的二级评论。 */
    PageResponse<FindChildCommentItemRspVO> findChildCommentPageList(
            FindChildCommentPageListReqVO request, String authorization);
}
