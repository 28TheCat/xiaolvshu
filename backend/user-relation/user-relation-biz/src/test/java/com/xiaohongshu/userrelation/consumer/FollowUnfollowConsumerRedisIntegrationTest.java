package com.xiaohongshu.userrelation.consumer;

import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.userrelation.constant.MQConstants;
import com.xiaohongshu.userrelation.constant.RedisKeyConstants;
import com.xiaohongshu.userrelation.domain.mapper.FollowingDOMapper;
import com.xiaohongshu.userrelation.model.dto.FollowUserMqDTO;
import com.xiaohongshu.userrelation.service.FollowRelationRedisCacheWriter;
import org.apache.rocketmq.common.message.Message;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Uses the local Redis container and unique IDs; no real user or database rows are changed. */
class FollowUnfollowConsumerRedisIntegrationTest {

    private static LettuceConnectionFactory connectionFactory;
    private static StringRedisTemplate redis;

    @BeforeAll
    static void connectToLocalRedis() {
        String password = System.getenv("USER_RELATION_TEST_REDIS_PASSWORD");
        assumeTrue(password != null && !password.isBlank(),
                "Set USER_RELATION_TEST_REDIS_PASSWORD to run the local Redis integration test");
        connectionFactory = new LettuceConnectionFactory("127.0.0.1", 6379);
        connectionFactory.setPassword(password);
        connectionFactory.afterPropertiesSet();
        connectionFactory.start();
        redis = new StringRedisTemplate(connectionFactory);
        redis.afterPropertiesSet();
    }

    @AfterAll
    static void closeRedisConnection() {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
    }

    @Test
    void followAndUnfollowMessagesUpdateTheFollowedUsersFollowersZset() {
        long baseId = System.currentTimeMillis() * 1000;
        String followerId = Long.toString(baseId + 1);
        String followedId = Long.toString(baseId + 2);
        String followingKey = RedisKeyConstants.buildFollowingListKey(followerId);
        String followersKey = RedisKeyConstants.buildFollowersListKey(followedId);

        try {
            FollowingDOMapper mapper = mock(FollowingDOMapper.class);
            when(mapper.selectByUserId(anyLong())).thenReturn(List.of());
            PlatformTransactionManager transactionManager = new PlatformTransactionManager() {
                @Override
                public TransactionStatus getTransaction(TransactionDefinition definition) {
                    return new SimpleTransactionStatus();
                }

                @Override
                public void commit(TransactionStatus status) {
                }

                @Override
                public void rollback(TransactionStatus status) {
                }
            };
            FollowUnfollowConsumer consumer = new FollowUnfollowConsumer(mapper,
                    transactionManager, new FollowRelationRedisCacheWriter(redis));
            ReflectionTestUtils.setField(consumer, "consumeRateLimiter", RateLimiter.create(5000));

            FollowUserMqDTO event = new FollowUserMqDTO();
            event.setFollowerId(followerId);
            event.setFollowedId(followedId);
            event.setEventTime(System.currentTimeMillis());
            Message followMessage = message(MQConstants.TAG_FOLLOW, event);
            consumer.onMessage(followMessage);

            assertNotNull(redis.opsForZSet().score(followersKey, followerId),
                    "follow consumer must insert the follower into the followed user's followers ZSet");
            assertNotNull(redis.opsForZSet().score(followingKey, followedId),
                    "follow consumer must keep the following ZSet in sync");

            consumer.onMessage(message(MQConstants.TAG_UNFOLLOW, event));

            assertNull(redis.opsForZSet().score(followersKey, followerId));
            assertNull(redis.opsForZSet().score(followingKey, followedId));
        } finally {
            redis.delete(List.of(followingKey, followersKey));
        }
    }

    private static Message message(String tag, FollowUserMqDTO event) {
        return new Message(MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW, tag,
                JsonUtils.toJsonString(event).getBytes(StandardCharsets.UTF_8));
    }
}
