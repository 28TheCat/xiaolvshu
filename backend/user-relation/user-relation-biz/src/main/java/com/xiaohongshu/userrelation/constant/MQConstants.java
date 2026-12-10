package com.xiaohongshu.userrelation.constant;

/** 用户关系服务使用的 RocketMQ 常量。 */
public final class MQConstants {

    /** Topic: 关注、取关共用一个。 */
    public static final String TOPIC_FOLLOW_OR_UNFOLLOW = "FollowUnfollowTopic";

    public static final String GROUP_FOLLOW_OR_UNFOLLOW = "xiaohashu_follow_unfollow_group_" + TOPIC_FOLLOW_OR_UNFOLLOW;

    /** 关注标签。 */
    public static final String TAG_FOLLOW = "Follow";

    /** 取关标签。 */
    public static final String TAG_UNFOLLOW = "Unfollow";
    /**
     * Topic: 粉丝数计数入库
     */
    public static final String TOPIC_COUNT_FANS_2_DB = "CountFans2DBTopic";
    private MQConstants() {
    }
}
