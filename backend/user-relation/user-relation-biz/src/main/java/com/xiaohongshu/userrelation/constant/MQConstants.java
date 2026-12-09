package com.xiaohongshu.userrelation.constant;

/** 用户关系服务使用的 RocketMQ 常量。 */
public final class MQConstants {

    /** Topic: 关注、取关共用一个。 */
    public static final String TOPIC_FOLLOW_OR_UNFOLLOW = "FollowUnfollowTopic";

    /** 关注标签。 */
    public static final String TAG_FOLLOW = "Follow";

    /** 取关标签。 */
    public static final String TAG_UNFOLLOW = "Unfollow";

    private MQConstants() {
    }
}
