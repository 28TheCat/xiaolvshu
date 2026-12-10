package com.xiaohongshu.count.consumer;

import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FollowUnfollowCountConsumerTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

    @Test
    void routesFansUpdatesToTheTargetUserAndPassesEventVersion() {
        FollowUnfollowCountConsumer consumer = new FollowUnfollowCountConsumer(redis, mock(RocketMQTemplate.class));
        List<String> keys = List.of("count:fans:2", "count:fans-event:1:2");
        when(redis.<Long>execute(any(), eq(keys), eq("10"), eq("1"))).thenReturn(1L);

        consumer.onMessage(event("{\"userId\":1,\"targetUserId\":2,\"type\":1,\"eventTime\":10}"));

        verify(redis).<Long>execute(any(), eq(keys), eq("10"), eq("1"));
    }

    @Test
    void rejectsInvalidCountEvents() {
        FollowUnfollowCountConsumer consumer = new FollowUnfollowCountConsumer(redis, mock(RocketMQTemplate.class));

        assertThrows(IllegalArgumentException.class,
                () -> consumer.onMessage(event("{\"userId\":1,\"targetUserId\":1,\"type\":1,\"eventTime\":10}")));
    }

    private MessageExt event(String body) {
        MessageExt message = new MessageExt();
        message.setTopic("CountFansTopic");
        message.setBody(body.getBytes(StandardCharsets.UTF_8));
        return message;
    }
}
