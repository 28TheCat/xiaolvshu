package com.xiaohongshu.userrelation.consumer;

import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.userrelation.constant.MQConstants;
import com.xiaohongshu.userrelation.config.RedisDistributedRateLimiter;
import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;
import com.xiaohongshu.userrelation.domain.dataobject.FollowingDO;
import com.xiaohongshu.userrelation.domain.mapper.FollowingDOMapper;
import com.xiaohongshu.userrelation.model.dto.FollowUserMqDTO;
import com.xiaohongshu.userrelation.service.FollowRelationRedisCacheWriter;
import com.xiaohongshu.userrelation.service.RelationMessageStore;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.SmartLifecycle;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;
import jakarta.annotation.Resource;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 关注与取关关系消息消费者。
 *
 * <p>以 RocketMQ 顺序批量模式监听关注/取关事件，
 * 结合本地与分布式双层限流、Redis 缓存时间戳防乱序以及数据库事务幂等写入，
 * 最终向下游发送计数变更消息。
 */
@Component
public class FollowUnfollowConsumer implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(FollowUnfollowConsumer.class);

    private final FollowingDOMapper followingDOMapper;
    private final TransactionTemplate transactionTemplate;
    private final FollowRelationRedisCacheWriter cacheWriter;
    private final RelationMessageStore messages;
    private final NotificationOutboxWriter notificationOutbox;
    private final String nameServer;
    private volatile DefaultMQPushConsumer consumer;

    @Resource(name = "followUnfollowMqConsumerRateLimiter")
    private RateLimiter consumeRateLimiter;

    @Resource(name = "followUnfollowMqConsumerDistributedRateLimiter")
    private RedisDistributedRateLimiter distributedRateLimiter;

    /**
     * 构造关注/取关消息消费者。
     *
     * @param followingDOMapper  关注关系表数据访问对象
     * @param transactionManager Spring 事务管理器，用于构建编程式事务模板
     * @param cacheWriter        Redis 关注关系缓存写入器
     * @param messages           关系 inbox 和计数 outbox
     */
    @Autowired
    public FollowUnfollowConsumer(FollowingDOMapper followingDOMapper,
                                  PlatformTransactionManager transactionManager,
                                  FollowRelationRedisCacheWriter cacheWriter,
                                  RelationMessageStore messages,
                                  NotificationOutboxWriter notificationOutbox,
                                  @Value("${rocketmq.name-server}") String nameServer) {
        this.followingDOMapper = followingDOMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.cacheWriter = cacheWriter;
        this.messages = messages;
        this.notificationOutbox = notificationOutbox;
        this.nameServer = nameServer;
    }

    /** 单条处理入口与顺序批量监听共用事务处理逻辑。 */
    public void onMessage(Message message) {
        consumeRateLimiter.acquire();
        distributedRateLimiter.acquire();
        apply(message);
    }

    private ConsumeOrderlyStatus consumeBatch(List<MessageExt> batch, ConsumeOrderlyContext context) {
        try {
            if (batch == null || batch.isEmpty()) return ConsumeOrderlyStatus.SUCCESS;
            consumeRateLimiter.acquire(batch.size());
            List<BatchRelationEvent> events = new ArrayList<>(batch.size());
            for (MessageExt message : batch) {
                distributedRateLimiter.acquire();
                boolean follow = MQConstants.TAG_FOLLOW.equals(message.getTags());
                if (!follow && !MQConstants.TAG_UNFOLLOW.equals(message.getTags())) continue;
                FollowUserMqDTO event = parseAndValidate(new String(message.getBody(), StandardCharsets.UTF_8));
                boolean legacy = !StringUtils.hasText(event.getEventId());
                event.ensureEventId(message.getTags());
                events.add(new BatchRelationEvent(message.getTags(), event, legacy));
            }
            applyBatch(events);
            return ConsumeOrderlyStatus.SUCCESS;
        } catch (Exception failure) {
            log.error("关注/取关批次处理失败，将由 RocketMQ 重试", failure);
            return ConsumeOrderlyStatus.SUSPEND_CURRENT_QUEUE_A_MOMENT;
        }
    }

    @Override
    public synchronized void start() {
        if (consumer != null) return;
        DefaultMQPushConsumer client = new DefaultMQPushConsumer(MQConstants.GROUP_FOLLOW_OR_UNFOLLOW);
        client.setNamesrvAddr(nameServer);
        client.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_FIRST_OFFSET);
        client.setConsumeMessageBatchMaxSize(100);
        client.setMaxReconsumeTimes(16);
        try {
            client.subscribe(MQConstants.TOPIC_FOLLOW_OR_UNFOLLOW,
                    MQConstants.TAG_FOLLOW + " || " + MQConstants.TAG_UNFOLLOW);
            client.registerMessageListener((MessageListenerOrderly) this::consumeBatch);
            client.start();
            consumer = client;
        } catch (Exception failure) {
            client.shutdown();
            throw new IllegalStateException("关注/取关批量消费者启动失败", failure);
        }
    }

    @Override public synchronized void stop() {
        if (consumer != null) { consumer.shutdown(); consumer = null; }
    }
    @Override public boolean isRunning() { return consumer != null; }
    @Override public boolean isAutoStartup() { return true; }
    @Override public int getPhase() { return Integer.MAX_VALUE - 100; }
    @Override public void stop(Runnable callback) { stop(); callback.run(); }

    private void apply(Message message) {
        String tag = message.getTags();
        boolean follow = MQConstants.TAG_FOLLOW.equals(tag);
        if (!follow && !MQConstants.TAG_UNFOLLOW.equals(tag)) {
            log.warn("忽略未知用户关系消息标签: {}", tag);
            return;
        }
        FollowUserMqDTO event = parseAndValidate(new String(message.getBody(), StandardCharsets.UTF_8));
        boolean legacy = !StringUtils.hasText(event.getEventId());
        event.ensureEventId(tag);

        // 旧消息可能早于版本表创建，沿用 Redis 标记过滤已过时的关注消息。
        if (legacy && follow && !updateCache(event, true)) return;

        long follower = Long.parseLong(event.getFollowerId());
        long followed = Long.parseLong(event.getFollowedId());
        Boolean synchronizeCache = transactionTemplate.execute(status -> {
            long version = messages.lockVersion(follower, followed);
            boolean pending = messages.register(event.getEventId());
            if (event.getEventTime() < version) return false;
            if (!pending) return true;

            boolean changed = follow ? insertRelation(follower, followed, event.getEventTime())
                    : deleteRelation(follower, followed);
            if (changed && follow && notificationOutbox != null) notificationOutbox.append("follow",
                    event.getEventId(), followed, follower, 3, "有人关注了你", Map.of("userId", follower));
            messages.advanceVersion(follower, followed, event.getEventTime());
            return true;
        });
        // 如果提交后 Redis 短暂失败，重投仍可补做缓存更新，版本判断保护更新的缓存状态。
        if (Boolean.TRUE.equals(synchronizeCache)) updateCache(event, follow);
    }

    private record BatchRelationEvent(String tag, FollowUserMqDTO event, boolean legacy) { }

    private record CacheSync(FollowUserMqDTO event, boolean follow) { }

    private void applyBatch(List<BatchRelationEvent> events) {
        if (events.isEmpty()) return;

        List<BatchRelationEvent> eligible = new ArrayList<>(events.size());
        for (BatchRelationEvent event : events) {
            boolean follow = MQConstants.TAG_FOLLOW.equals(event.tag());
            if (event.legacy() && follow && !updateCache(event.event(), true)) continue;
            eligible.add(event);
        }
        if (eligible.isEmpty()) return;

        List<CacheSync> cacheSyncs = transactionTemplate.execute(status -> {
            Map<RelationKey, Boolean> initialStates = new LinkedHashMap<>();
            Map<RelationKey, Boolean> currentStates = new LinkedHashMap<>();
            Map<RelationKey, FollowUserMqDTO> finalEvents = new LinkedHashMap<>();
            List<CacheSync> syncs = new ArrayList<>();

            for (BatchRelationEvent batchEvent : eligible) {
                FollowUserMqDTO event = batchEvent.event();
                boolean follow = MQConstants.TAG_FOLLOW.equals(batchEvent.tag());
                long follower = Long.parseLong(event.getFollowerId());
                long followed = Long.parseLong(event.getFollowedId());
                RelationKey key = new RelationKey(follower, followed);

                long version = messages.lockVersion(follower, followed);
                boolean pending = messages.register(event.getEventId());
                if (event.getEventTime() < version) continue;
                if (!pending) {
                    syncs.add(new CacheSync(event, follow));
                    continue;
                }

                if (!currentStates.containsKey(key)) {
                    boolean exists = followingDOMapper.selectByUserId(follower).stream()
                            .anyMatch(row -> Long.valueOf(followed).equals(row.getFollowingUserId()));
                    initialStates.put(key, exists);
                    currentStates.put(key, exists);
                }
                boolean wasFollowing = currentStates.get(key);
                if (wasFollowing != follow) {
                    currentStates.put(key, follow);
                    finalEvents.put(key, event);
                }
                messages.advanceVersion(follower, followed, event.getEventTime());
                syncs.add(new CacheSync(event, follow));
            }

            List<FollowingDO> inserts = new ArrayList<>();
            List<FollowingDO> deletes = new ArrayList<>();
            for (Map.Entry<RelationKey, Boolean> entry : currentStates.entrySet()) {
                RelationKey key = entry.getKey();
                boolean initial = initialStates.get(key);
                boolean current = entry.getValue();
                if (initial == current) continue;

                FollowUserMqDTO finalEvent = finalEvents.get(key);
                FollowingDO row = new FollowingDO();
                row.setUserId(key.followerId());
                row.setFollowingUserId(key.followedId());
                if (current) {
                    row.setCreateTime(LocalDateTime.ofInstant(
                            Instant.ofEpochMilli(finalEvent.getEventTime()), ZoneId.systemDefault()));
                    inserts.add(row);
                } else {
                    deletes.add(row);
                }
            }

            if (!inserts.isEmpty()) {
                followingDOMapper.insertFollowBatch(inserts);
                followingDOMapper.insertFollowerBatch(inserts);
                for (Map.Entry<RelationKey, Boolean> entry : currentStates.entrySet()) {
                    if (!entry.getValue() || initialStates.get(entry.getKey())) continue;
                    FollowUserMqDTO followEvent = finalEvents.get(entry.getKey());
                    if (followEvent != null && notificationOutbox != null) notificationOutbox.append("follow",
                            followEvent.getEventId(), entry.getKey().followedId(), entry.getKey().followerId(),
                            3, "有人关注了你", Map.of("userId", entry.getKey().followerId()));
                }
            }
            if (!deletes.isEmpty()) {
                followingDOMapper.deleteFollowBatch(deletes);
                followingDOMapper.deleteFollowerBatch(deletes);
            }
            return syncs;
        });
        if (cacheSyncs == null) throw new IllegalStateException("关注关系批量事务未返回结果");
        for (CacheSync sync : cacheSyncs) updateCache(sync.event(), sync.follow());
    }

    private record RelationKey(long followerId, long followedId) { }

    private boolean updateCache(FollowUserMqDTO event, boolean follow) {
        return follow ? cacheWriter.addFollow(event.getFollowerId(), event.getFollowedId(), event.getEventTime())
                : cacheWriter.removeFollow(event.getFollowerId(), event.getFollowedId(), event.getEventTime());
    }

    private boolean insertRelation(long follower, long followed, long eventTime) {
        boolean alreadyExists = followingDOMapper.selectByUserId(follower).stream()
                .anyMatch(existing -> Long.valueOf(followed).equals(existing.getFollowingUserId()));
        if (alreadyExists) return false;

        FollowingDO following = new FollowingDO();
        following.setUserId(follower);
        following.setFollowingUserId(followed);
        following.setCreateTime(LocalDateTime.ofInstant(Instant.ofEpochMilli(eventTime), ZoneId.systemDefault()));
        followingDOMapper.insertFollow(following);
        followingDOMapper.insertFollower(following);
        return true;
    }

    private boolean deleteRelation(long follower, long followed) {
        int rows = followingDOMapper.deleteFollow(follower, followed);
        followingDOMapper.deleteFollower(followed, follower);
        return rows > 0;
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
