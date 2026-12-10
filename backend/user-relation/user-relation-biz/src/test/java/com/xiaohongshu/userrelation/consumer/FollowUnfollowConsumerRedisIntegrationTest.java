package com.xiaohongshu.userrelation.consumer;

import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.userrelation.constant.MQConstants;
import com.xiaohongshu.userrelation.constant.RedisKeyConstants;
import com.xiaohongshu.userrelation.config.RedisDistributedRateLimiter;
import com.xiaohongshu.userrelation.domain.mapper.FollowingDOMapper;
import com.xiaohongshu.userrelation.model.dto.FollowUserMqDTO;
import com.xiaohongshu.userrelation.service.FollowRelationRedisCacheWriter;
import com.xiaohongshu.userrelation.service.RelationMessageStore;
import com.xiaohongshu.userrelation.rpc.UserRpcService;
import com.xiaohongshu.userrelation.service.impl.UserRelationServiceImpl;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
        RedisStandaloneConfiguration redisConfiguration =
                new RedisStandaloneConfiguration("127.0.0.1", 6379);
        redisConfiguration.setPassword(RedisPassword.of(password));
        connectionFactory = new LettuceConnectionFactory(redisConfiguration);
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
        String eventKey = RedisKeyConstants.buildRelationEventKey(followerId, followedId);
        String limiterKey = eventKey + ":limiter";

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
            FollowUnfollowConsumer consumer = consumer(mapper, transactionManager,
                    new FollowRelationRedisCacheWriter(redis), limiterKey);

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

            event.setEventTime(event.getEventTime() + 1);
            consumer.onMessage(message(MQConstants.TAG_UNFOLLOW, event));

            assertNull(redis.opsForZSet().score(followersKey, followerId));
            assertNull(redis.opsForZSet().score(followingKey, followedId));
        } finally {
            redis.delete(List.of(followingKey, followersKey, eventKey, limiterKey));
        }
    }

    @Test
    void staleFollowMessageCannotUndoANewerUnfollow() {
        long baseId = System.currentTimeMillis() * 1000 + 100;
        String followerId = Long.toString(baseId + 1);
        String followedId = Long.toString(baseId + 2);
        String followingKey = RedisKeyConstants.buildFollowingListKey(followerId);
        String followersKey = RedisKeyConstants.buildFollowersListKey(followedId);
        String eventKey = RedisKeyConstants.buildRelationEventKey(followerId, followedId);
        String limiterKey = eventKey + ":limiter";

        try {
            FollowingDOMapper mapper = mock(FollowingDOMapper.class);
            when(mapper.selectByUserId(anyLong())).thenReturn(List.of());
            RocketMQTemplate rocketMQ = mock(RocketMQTemplate.class);
            UserRelationServiceImpl relationService = new UserRelationServiceImpl(redis,
                    mock(UserRpcService.class), mapper, rocketMQ);

            // Exercise the real API Lua scripts: API follow then unfollow updates Redis before MQ consume.
            relationService.follow(followerId, followedId);
            long followTime = Math.round(redis.opsForZSet().score(followingKey, followedId));
            relationService.unfollow(followerId, followedId);
            String latestEvent = redis.opsForValue().get(eventKey);
            long unfollowTime = Long.parseLong(latestEvent.substring(0, latestEvent.indexOf(':')));

            FollowUnfollowConsumer consumer = consumer(mapper, noOpTransactionManager(),
                    new FollowRelationRedisCacheWriter(redis), limiterKey);

            FollowUserMqDTO staleFollow = event(followerId, followedId, followTime);
            consumer.onMessage(message(MQConstants.TAG_FOLLOW, staleFollow));
            assertNull(redis.opsForZSet().score(followersKey, followerId));
            verify(mapper, never()).insertFollow(org.mockito.ArgumentMatchers.any());

            // The newer unfollow may be delivered first; replaying it stays idempotent.
            consumer.onMessage(message(MQConstants.TAG_UNFOLLOW,
                    event(followerId, followedId, unfollowTime)));
            assertNull(redis.opsForZSet().score(followingKey, followedId));
            assertNull(redis.opsForZSet().score(followersKey, followerId));
            verify(mapper).deleteFollow(Long.valueOf(followerId), Long.valueOf(followedId));
        } finally {
            redis.delete(List.of(followingKey, followersKey, eventKey, limiterKey));
        }
    }

    @Test
    void separateConsumerInstancesShareOneRedisRateLimitBucket() {
        String limiterKey = "test:user-relation:shared-rate:" + System.nanoTime();
        try {
            RedisDistributedRateLimiter instanceA = new RedisDistributedRateLimiter(redis, limiterKey, 4);
            RedisDistributedRateLimiter instanceB = new RedisDistributedRateLimiter(redis, limiterKey, 4);

            instanceA.acquire();
            instanceB.acquire();
            instanceA.acquire();
            instanceB.acquire();

            long startedAt = System.nanoTime();
            instanceA.acquire();
            long waitMillis = java.util.concurrent.TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - startedAt);
            org.junit.jupiter.api.Assertions.assertTrue(waitMillis >= 150,
                    "the fifth permit across two instances must wait on their shared bucket");
        } finally {
            redis.delete(limiterKey);
        }
    }

    private static PlatformTransactionManager noOpTransactionManager() {
        return new PlatformTransactionManager() {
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
    }

    private FollowUnfollowConsumer consumer(FollowingDOMapper mapper,
                                            PlatformTransactionManager transactionManager,
                                            FollowRelationRedisCacheWriter cacheWriter,
                                            String limiterKey) {
        RelationMessageStore messages = mock(RelationMessageStore.class);
        when(messages.register(org.mockito.ArgumentMatchers.anyString())).thenReturn(true);
        FollowUnfollowConsumer consumer = new FollowUnfollowConsumer(mapper,
                transactionManager, cacheWriter, messages, "");
        ReflectionTestUtils.setField(consumer, "consumeRateLimiter", RateLimiter.create(5000));
        ReflectionTestUtils.setField(consumer, "distributedRateLimiter",
                new RedisDistributedRateLimiter(redis, limiterKey, 5000));
        return consumer;
    }

    private static FollowUserMqDTO event(String followerId, String followedId, long eventTime) {
        FollowUserMqDTO event = new FollowUserMqDTO();
        event.setFollowerId(followerId);
        event.setFollowedId(followedId);
        event.setEventTime(eventTime);
        return event;
    }

    private static Message message(String tag, FollowUserMqDTO event) {
        return new Message(MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW, tag,
                JsonUtils.toJsonString(event).getBytes(StandardCharsets.UTF_8));
    }
}
