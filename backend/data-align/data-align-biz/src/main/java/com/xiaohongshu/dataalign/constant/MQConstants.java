package com.xiaohongshu.dataalign.constant;

/** RocketMQ topics consumed by the data alignment service. */
public interface MQConstants {

    String TOPIC_FOLLOW_UNFOLLOW = "FollowUnfollowTopic";
    String FOLLOW_UNFOLLOW_TAGS = "Follow || Unfollow";

    /** Topic: 关注数变更入库 */
    String TOPIC_COUNT_FOLLOWING_2_DB = "CountFollowing2DBTopic";

    /** Topic: 粉丝数变更入库 */
    String TOPIC_COUNT_FANS_2_DB = "CountFans2DBTopic";

    /** Topic: 粉丝数快照入库 */
    String TOPIC_COUNT_FANS_SNAPSHOT_2_DB = "CountFansSnapshot2DBTopic";

    /** Topic: 笔记点赞、取消点赞事件 */
    String TOPIC_COUNT_NOTE_LIKE = "NoteUnlikeTopic";

    /** Topic: 笔记发布、删除事件 */
    String TOPIC_NOTE_OPERATE = "NoteOperateTopic";
}
