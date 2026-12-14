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
    /** Note author resolved by note service before publishing the comment event. */
    private Long noteAuthorId;

    /** 评论正文 UUID。 */
    private String contentId;

    /** 评论主键，由分布式 ID 服务生成。 */
    private Long commentId;

    /** 评论正文是否为空（纯图片评论）。 */
    private Boolean contentEmpty;

    /** 评论内容。 */
    private String content;

    /** 评论图片链接。 */
    private String imageUrl;

    /** 回复的哪个评论（评论 ID）。 */
    private Long replyCommentId;

    /** 所属一级评论 ID；一级评论为 0。 */
    private Long parentCommentId;

    /** 评论层级：一级为 0，二级为 1。 */
    private Byte level;

    /** 被回复用户 ID。 */
    private Long replyUserId;

    /** 发布时间。 */
    private LocalDateTime createTime;

    /** 发布者 ID。 */
    private Long creatorId;

    /** 评论分区年月。 */
    private String yearMonth;
}
