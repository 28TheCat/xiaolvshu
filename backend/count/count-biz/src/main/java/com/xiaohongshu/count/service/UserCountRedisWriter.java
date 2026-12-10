package com.xiaohongshu.count.service;

import com.xiaohongshu.count.constant.RedisKeyConstants;
import com.xiaohongshu.count.model.dto.CountFollowUnfollowMqDTO;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import java.util.List;

/** Atomically updates a user's count and relation event version in one Redis hash. */
@Component
public class UserCountRedisWriter {

    private static final DefaultRedisScript<Long> APPLY_RELATION_EVENT = new DefaultRedisScript<>();

    static {
        APPLY_RELATION_EVENT.setLocation(new ClassPathResource("lua/update_user_count.lua"));
        APPLY_RELATION_EVENT.setResultType(Long.class);
    }

    private final StringRedisTemplate redis;

    public UserCountRedisWriter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public Long incrementFollowing(CountFollowUnfollowMqDTO event) {
        return update(event, event.getUserId(), event.getTargetUserId(), RedisKeyConstants.FIELD_FOLLOWING_TOTAL);
    }

    public CountUpdateResult incrementFollowingWithDelta(CountFollowUnfollowMqDTO event) {
        return updateWithDelta(event, event.getUserId(), event.getTargetUserId(),
                RedisKeyConstants.FIELD_FOLLOWING_TOTAL);
    }

    public Long incrementFans(CountFollowUnfollowMqDTO event) {
        return incrementFansWithDelta(event).total();
    }

    public CountUpdateResult incrementFansWithDelta(CountFollowUnfollowMqDTO event) {
        return updateWithDelta(event, event.getTargetUserId(), event.getUserId(), RedisKeyConstants.FIELD_FANS_TOTAL);
    }

    private Long update(CountFollowUnfollowMqDTO event, Long countOwnerId, Long relationUserId, String countField) {
        return updateWithDelta(event, countOwnerId, relationUserId, countField).total();
    }

    private CountUpdateResult updateWithDelta(CountFollowUnfollowMqDTO event, Long countOwnerId,
                                               Long relationUserId, String countField) {
        Assert.notNull(event, "计数 MQ 消息不能为空");
        Assert.isTrue(event.getUserId() != null && event.getUserId() > 0, "userId 必须为正数");
        Assert.isTrue(event.getTargetUserId() != null && event.getTargetUserId() > 0, "targetUserId 必须为正数");
        Assert.isTrue(!event.getUserId().equals(event.getTargetUserId()), "不能关注自己");
        Assert.isTrue(event.getType() != null && (event.getType() == 0 || event.getType() == 1), "type 只支持 0 或 1");
        Assert.isTrue(event.getEventTime() != null && event.getEventTime() > 0, "eventTime 必须为正数");

        Long delta = redis.execute(APPLY_RELATION_EVENT,
                List.of(RedisKeyConstants.buildCountUserKey(countOwnerId)),
                countField,
                RedisKeyConstants.buildRelationEventField(relationUserId),
                Long.toString(event.getEventTime()),
                Integer.toString(event.getType()));
        if (delta == null) {
            throw new IllegalStateException("Redis 用户计数脚本未返回结果");
        }
        Object totalValue = redis.opsForHash().get(RedisKeyConstants.buildCountUserKey(countOwnerId), countField);
        if (totalValue == null) {
            throw new IllegalStateException("Redis 用户计数写入后读取失败");
        }
        return new CountUpdateResult(Long.parseLong(totalValue.toString()), delta);
    }

    public record CountUpdateResult(Long total, Long delta) {
    }
}
