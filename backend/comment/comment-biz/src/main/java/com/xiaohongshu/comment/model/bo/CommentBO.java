package com.xiaohongshu.comment.model.bo;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Value;

/** 消费评论消息时整理出的业务对象。 */
@Value
@Builder
public class CommentBO {
    Long id;
    Long noteId;
    Long noteAuthorId;
    Long userId;
    String contentUuid;
    String content;
    Boolean isContentEmpty;
    String imageUrl;
    Byte level;
    Long replyTotal;
    Long likeTotal;
    Long parentId;
    Long replyCommentId;
    Long replyUserId;
    Byte isTop;
    LocalDateTime createTime;
    LocalDateTime updateTime;
}
