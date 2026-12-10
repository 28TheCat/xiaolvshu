package com.xiaohongshu.comment.model.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 评论消息传输对象。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentDTO {

    /** 笔记 ID。 */
    private Long noteId;

    /** 评论正文 UUID。 */
    private String contentId;

    /** 评论内容。 */
    private String content;

    /** 评论图片链接。 */
    private String imageUrl;

    /** 回复的哪个评论（评论 ID）。 */
    private Long replyCommentId;

    /** 发布时间。 */
    private LocalDateTime createTime;

    /** 发布者 ID。 */
    private Long creatorId;

    /** 评论分区年月。 */
    private String yearMonth;
}
