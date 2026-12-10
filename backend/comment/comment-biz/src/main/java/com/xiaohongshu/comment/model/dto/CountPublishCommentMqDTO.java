package com.xiaohongshu.comment.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 评论发布计数消息传输对象。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CountPublishCommentMqDTO {

    /** 笔记 ID。 */
    private Long noteId;

    /** 评论 ID。 */
    private Long commentId;
}
