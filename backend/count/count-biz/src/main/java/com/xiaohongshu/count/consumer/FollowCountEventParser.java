package com.xiaohongshu.count.consumer;

import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.count.constant.MQConstants;
import com.xiaohongshu.count.model.dto.CountFollowUnfollowMqDTO;
import java.nio.charset.StandardCharsets;
import org.apache.rocketmq.common.message.MessageExt;

/** Parses follow API events shared by the following-count and fan-count consumers. */
final class FollowCountEventParser {
    private FollowCountEventParser() { }

    static CountFollowUnfollowMqDTO parse(MessageExt message) {
        Integer type = switch (message.getTags() == null ? "" : message.getTags()) {
            case MQConstants.TAG_FOLLOW -> 1;
            case MQConstants.TAG_UNFOLLOW -> 0;
            default -> throw new IllegalArgumentException("关注计数消息 Tag 无效");
        };
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        FollowEvent event = JsonUtils.fromJsonString(body, FollowEvent.class);
        if (event == null || event.followerId() == null || event.followedId() == null
                || event.eventTime() <= 0) {
            throw new IllegalArgumentException("关注计数消息字段无效");
        }

        long followerId = parseUserId(event.followerId());
        long followedId = parseUserId(event.followedId());
        if (followerId == followedId) throw new IllegalArgumentException("不能关注自己");

        CountFollowUnfollowMqDTO dto = new CountFollowUnfollowMqDTO();
        dto.setUserId(followerId);
        dto.setTargetUserId(followedId);
        dto.setType(type);
        dto.setEventTime(event.eventTime());
        return dto;
    }

    private static long parseUserId(String value) {
        try {
            long userId = Long.parseLong(value);
            if (userId <= 0) throw new IllegalArgumentException("用户 ID 必须为正数");
            return userId;
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException("关注计数消息中的用户 ID 无效", failure);
        }
    }

    private record FollowEvent(String followerId, String followedId, long eventTime) { }
}
