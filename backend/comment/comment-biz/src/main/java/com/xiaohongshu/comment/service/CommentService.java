package com.xiaohongshu.comment.service;

import com.xiaohongshu.comment.api.PublishCommentRequest;

/** 评论业务接口。 */
public interface CommentService {

    /** 发布评论。 */
    void publishComment(PublishCommentRequest request);
}
