package com.xiaohongshu.comment.constant;

/** RocketMQ topics used by the comment service. */
public interface MQConstants {

    /** Topic: 评论发布 */
    String TOPIC_PUBLISH_COMMENT = "PublishCommentTopic";

    /** Tag: 评论发布消息 */
    String TAG_PUBLISH_COMMENT = "PUBLISH_COMMENT";
}
