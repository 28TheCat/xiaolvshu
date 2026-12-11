package com.xiaohongshu.kv.service;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.dto.req.AddCommentContentReqDTO;
import com.xiaohongshu.kv.dto.req.BatchFindCommentContentReqDTO;
import com.xiaohongshu.kv.dto.rsp.FindCommentContentRspDTO;
import java.util.List;

/** 评论内容业务接口。 */
public interface CommentContentService {

    /** 批量添加评论内容。 */
    Response<Void> batchAddCommentContent(List<AddCommentContentReqDTO> requests);

    /** 按笔记及评论正文 ID 批量查询评论内容。 */
    Response<List<FindCommentContentRspDTO>> batchFindCommentContent(BatchFindCommentContentReqDTO request);
}
