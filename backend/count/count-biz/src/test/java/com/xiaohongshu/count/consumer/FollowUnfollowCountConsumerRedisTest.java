package com.xiaohongshu.count.consumer;

import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class FollowUnfollowCountConsumerRedisTest {

    private static LettuceConnectionFactory connectionFactory;
    private static StringRedisTemplate redis;

    @BeforeAll
    static void connectToTestRedis() {
        String port = System.getenv("COUNT_TEST_REDIS_PORT");
        assumeTrue(port != null, "Set COUNT_TEST_REDIS_PORT to an isolated local Redis instance");
        connectionFactory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration("127.0.0.1", Integer.parseInt(port)));
        connectionFactory.afterPropertiesSet();
        redis = new StringRedisTemplate(connectionFactory);
    }

    @AfterAll
    static void closeRedisConnection() {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
    }

    @Test
    void updatesFansOnceAndIgnoresDuplicateAndStaleEvents() {
        long follower = 9900012345678901L;
        long followed = 9900012345678902L;
        String fansKey = "count:fans:" + followed;
        String versionKey = "count:fans-event:" + follower + ":" + followed;
        FollowUnfollowCountConsumer consumer = new FollowUnfollowCountConsumer(
                redis, org.mockito.Mockito.mock(RocketMQTemplate.class));
        try {
            consumer.onMessage(event(follower, followed, 1, 1000));
            consumer.onMessage(event(follower, followed, 1, 1000));
            consumer.onMessage(event(follower, followed, 0, 999));
            assertEquals("1", redis.opsForValue().get(fansKey));

            consumer.onMessage(event(follower, followed, 0, 1001));
            consumer.onMessage(event(follower, followed, 0, 1001));
            assertEquals("0", redis.opsForValue().get(fansKey));
        } finally {
            redis.delete(List.of(fansKey, versionKey));
        }
    }

    private static MessageExt event(long userId, long targetUserId, int type, long time) {
        MessageExt message = new MessageExt();
        message.setTopic("CountFansTopic");
        message.setBody(("""
                {"userId":%d,"targetUserId":%d,"type":%d,"eventTime":%d}
                """).formatted(userId, targetUserId, type, time).getBytes(StandardCharsets.UTF_8));
        return message;
    }
}
