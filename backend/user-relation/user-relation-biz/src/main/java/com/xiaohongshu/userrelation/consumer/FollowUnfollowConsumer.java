package com.xiaohongshu.userrelation.consumer;

import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.userrelation.constant.MQConstants;
import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.userrelation.domain.dataobject.FollowingDO;
import com.xiaohongshu.userrelation.domain.mapper.FollowingDOMapper;
import com.xiaohongshu.userrelation.model.dto.FollowUserMqDTO;
import com.xiaohongshu.userrelation.service.FollowRelationRedisCacheWriter;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import jakarta.annotation.Resource;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import java.nio.charset.StandardCharsets;

/** 消费关注和取关关系消息。 */
@Component
@RocketMQMessageListener(
        consumerGroup = "xiaohashu_follow_unfollow_group",
        topic = MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW,
        selectorExpression = MQConstants.TAG_FOLLOW + " || " + MQConstants.TAG_UNFOLLOW,
        messageModel = MessageModel.CLUSTERING,
        maxReconsumeTimes = 16)
public class FollowUnfollowConsumer implements RocketMQListener<Message> {

    private static final Logger log = LoggerFactory.getLogger(FollowUnfollowConsumer.class);

    private final FollowingDOMapper followingDOMapper;
    private final TransactionTemplate transactionTemplate;
    private final FollowRelationRedisCacheWriter cacheWriter;

    @Resource(name = "followUnfollowMqConsumerRateLimiter")
    private RateLimiter consumeRateLimiter;

    public FollowUnfollowConsumer(FollowingDOMapper followingDOMapper,
                                  PlatformTransactionManager transactionManager,
                                  FollowRelationRedisCacheWriter cacheWriter) {
        this.followingDOMapper = followingDOMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.cacheWriter = cacheWriter;
    }

    @Override
    public void onMessage(Message message) {
        // 平滑控制数据库消费速率；未获取令牌前不进入事务和数据库写入。
        consumeRateLimiter.acquire();
        // 消息体
        String bodyJsonStr = new String(message.getBody(), StandardCharsets.UTF_8);
        // 标签
        String tags = message.getTags();

        log.info("==> FollowUnfollowConsumer 消费了消息 {}, tags: {}", bodyJsonStr, tags);

        if (MQConstants.TAG_FOLLOW.equals(tags)) {
            handleFollowTagMessage(bodyJsonStr);
        } else if (MQConstants.TAG_UNFOLLOW.equals(tags)) {
            handleUnfollowTagMessage(bodyJsonStr);
        } else {
            log.warn("忽略未知用户关系消息标签: {}", tags);
        }
    }

    private void handleFollowTagMessage(String bodyJsonStr) {
        FollowUserMqDTO event = parseAndValidate(bodyJsonStr);
        FollowingDO following = new FollowingDO();
        following.setUserId(Long.valueOf(event.getFollowerId()));
        following.setFollowingUserId(Long.valueOf(event.getFollowedId()));
        following.setCreateTime(LocalDateTime.ofInstant(
                Instant.ofEpochMilli(event.getEventTime()), ZoneId.systemDefault()));
        transactionTemplate.executeWithoutResult(status -> {
            boolean alreadyExists = followingDOMapper.selectByUserId(following.getUserId()).stream()
                    .anyMatch(existing -> following.getFollowingUserId().equals(existing.getFollowingUserId()));
            if (alreadyExists) {
                log.info("关注关系已存在，按重复 MQ 消息幂等处理, followerId: {}, followedId: {}",
                        event.getFollowerId(), event.getFollowedId());
                return;
            }
            followingDOMapper.insertFollow(following);
            followingDOMapper.insertFollower(following);
        });
        cacheWriter.addFollow(event.getFollowerId(), event.getFollowedId(), event.getEventTime());
    }

    private void handleUnfollowTagMessage(String bodyJsonStr) {
        FollowUserMqDTO event = parseAndValidate(bodyJsonStr);
        transactionTemplate.executeWithoutResult(status -> {
            followingDOMapper.deleteFollow(
                    Long.valueOf(event.getFollowerId()), Long.valueOf(event.getFollowedId()));
            followingDOMapper.deleteFollower(
                    Long.valueOf(event.getFollowedId()), Long.valueOf(event.getFollowerId()));
        });
        cacheWriter.removeFollow(event.getFollowerId(), event.getFollowedId());
    }

    private FollowUserMqDTO parseAndValidate(String bodyJsonStr) {
        FollowUserMqDTO event = JsonUtils.fromJsonString(bodyJsonStr, FollowUserMqDTO.class);
        if (event == null || !StringUtils.hasText(event.getFollowerId())
                || !StringUtils.hasText(event.getFollowedId()) || event.getEventTime() <= 0) {
            throw new IllegalArgumentException("用户关系 MQ 消息字段无效");
        }
        // Validate IDs before issuing a database statement.
        Long.valueOf(event.getFollowerId());
        Long.valueOf(event.getFollowedId());
        return event;
    }
}
