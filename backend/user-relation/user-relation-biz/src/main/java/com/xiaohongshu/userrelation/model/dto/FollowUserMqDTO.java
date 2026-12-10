package com.xiaohongshu.userrelation.model.dto;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** 用户关注事件消息体。 */
public class FollowUserMqDTO {

    private String eventId;

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    /** 旧消息没有事件 ID，使用关系、动作和事件时间生成可重现的 ID。 */
    public void ensureEventId(String tag) {
        if (eventId == null || eventId.isBlank()) {
            String identity = followerId + ":" + followedId + ":" + tag + ":" + eventTime;
            eventId = UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString();
        }
    }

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
