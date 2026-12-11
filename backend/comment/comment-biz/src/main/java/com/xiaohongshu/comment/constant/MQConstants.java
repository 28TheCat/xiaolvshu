package com.xiaohongshu.comment.constant;

/** RocketMQ topics used by the comment service. */
public interface MQConstants {

    /** Topic: 评论发布 */
    String TOPIC_PUBLISH_COMMENT = "PublishCommentTopic";

    /** Tag: 评论发布消息 */
    String TAG_PUBLISH_COMMENT = "PUBLISH_COMMENT";

    /** Topic: 评论点赞、取消点赞事件。 */
    String TOPIC_COMMENT_LIKE_UNLIKE = "CommentLikeUnlikeTopic";
    String GROUP_COMMENT_LIKE_UNLIKE = "xiaohashu_comment_group_" + TOPIC_COMMENT_LIKE_UNLIKE;
    String TAG_LIKE = "Like";
    String TAG_UNLIKE = "UnLike";

    /** 评论删除后通知各实例清理本地缓存。 */
    String TOPIC_DELETE_COMMENT_LOCAL_CACHE = "DeleteCommentDetailLocalCacheTopic";

    /** 评论删除后的异步关联处理事件。 */
    String TOPIC_DELETE_COMMENT = "DeleteCommentTopic";
    String TAG_DELETE_COMMENT = "DELETE_COMMENT";
}
