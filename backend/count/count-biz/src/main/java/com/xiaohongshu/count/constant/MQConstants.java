package com.xiaohongshu.count.constant;

/** Count service RocketMQ topics. */
public final class MQConstants {

    public static final String TOPIC_COUNT_FOLLOWING_2_DB = "CountFollowing2DBTopic";
    public static final String TOPIC_COUNT_FANS_2_DB = "CountFans2DBTopic";
    public static final String TOPIC_COUNT_FANS_SNAPSHOT_2_DB = "CountFansSnapshot2DBTopic";
    public static final String TOPIC_NOTE_LIKE_UNLIKE = "NoteUnlikeTopic";
    public static final String TOPIC_PUBLISH_COMMENT = "PublishCommentTopic";
    public static final String TOPIC_COMMENT_LIKE_UNLIKE = "CommentLikeUnlikeTopic";
    public static final String TAG_PUBLISH_COMMENT = "PUBLISH_COMMENT";
    public static final String TOPIC_FOLLOW_UNFOLLOW = "FollowUnfollowTopic";
    public static final String TAG_FOLLOW = "Follow";
    public static final String TAG_UNFOLLOW = "Unfollow";

    private MQConstants() {
    }
}
