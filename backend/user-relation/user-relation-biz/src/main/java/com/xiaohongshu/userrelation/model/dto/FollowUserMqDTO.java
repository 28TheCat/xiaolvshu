package com.xiaohongshu.userrelation.model.dto;

/** 用户关注事件消息体。 */
public class FollowUserMqDTO {

    /** 发起关注的用户 ID。 */
    private String followerId;

    /** 被关注的用户 ID。 */
    private String followedId;

    /** 关注或取关事件发生时间戳，单位为毫秒。 */
    private long eventTime;

    public String getFollowerId() {
        return followerId;
    }

    public void setFollowerId(String followerId) {
        this.followerId = followerId;
    }

    public String getFollowedId() {
        return followedId;
    }

    public void setFollowedId(String followedId) {
        this.followedId = followedId;
    }

    public long getEventTime() {
        return eventTime;
    }

    public void setEventTime(long eventTime) {
        this.eventTime = eventTime;
    }
}
