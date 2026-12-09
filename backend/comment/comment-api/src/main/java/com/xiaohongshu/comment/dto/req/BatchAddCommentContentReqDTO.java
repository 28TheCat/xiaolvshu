package com.xiaohongshu.comment.dto.req;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** 批量新增评论内容请求。 */
public class BatchAddCommentContentReqDTO {

    @NotEmpty(message = "评论内容集合不能为空")
    @Valid
    private List<CommentContentReqDTO> comments;

    public List<CommentContentReqDTO> getComments() {
        return comments;
    }

    public void setComments(List<CommentContentReqDTO> comments) {
        this.comments = comments;
    }
}
