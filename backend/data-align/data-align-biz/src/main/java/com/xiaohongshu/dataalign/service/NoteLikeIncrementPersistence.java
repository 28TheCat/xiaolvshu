package com.xiaohongshu.dataalign.service;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.dataalign.constant.TableConstants;
import com.xiaohongshu.dataalign.domain.mapper.NoteLikeIncrementMapper;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Persists today's note and author IDs affected by like changes. */
@Service
public class NoteLikeIncrementPersistence {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final long BIT_COUNT = 1L << 26;
    private static final int HASH_COUNT = 7;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DefaultRedisScript<Long> BLOOM_CONTAINS = new DefaultRedisScript<>(
            "for i = 1, #ARGV do if redis.call('GETBIT', KEYS[1], ARGV[i]) == 0 then return 0 end end; return 1",
            Long.class);
    private static final DefaultRedisScript<Long> BLOOM_ADD = new DefaultRedisScript<>(
            "for i = 1, #ARGV do redis.call('SETBIT', KEYS[1], ARGV[i], 1) end; redis.call('EXPIRE', KEYS[1], 259200); return 1", Long.class);

    private final NoteLikeIncrementMapper mapper;
    private final StringRedisTemplate redis;
    private final int tableShards;

    public NoteLikeIncrementPersistence(NoteLikeIncrementMapper mapper, StringRedisTemplate redis,
            @Value("${table.shards}") int tableShards) {
        if (tableShards <= 0) throw new IllegalArgumentException("table.shards 必须大于 0");
        this.mapper = mapper;
        this.redis = redis;
        this.tableShards = tableShards;
    }

    /** Stores each affected note and its publisher once per day; database rows remain authoritative. */
    @Transactional(rollbackFor = Exception.class)
    public void persist(long noteId) {
        String date = LocalDate.now(BUSINESS_ZONE).format(DATE_FORMAT);
        Long publisherId = mapper.selectNotePublisherId(noteId);
        if (publisherId == null || publisherId <= 0) return;

        String noteSuffix = TableConstants.buildTableNameSuffix(date,
                Math.floorMod(noteId, tableShards));
        String publisherSuffix = TableConstants.buildTableNameSuffix(date,
                Math.floorMod(publisherId, tableShards));
        String noteBloomKey = RedisKeyConstants.buildBloomUserNoteLikeNoteIdListKey(date);
        String publisherBloomKey = RedisKeyConstants.buildBloomUserNoteLikeUserIdListKey(date);

        boolean noteExists = existsOrBloomHit(noteBloomKey, noteId,
                () -> mapper.existsNoteLikeChange(noteSuffix, noteId) > 0);
        boolean publisherExists = existsOrBloomHit(publisherBloomKey, publisherId,
                () -> mapper.existsPublisherLikeChange(publisherSuffix, publisherId) > 0);

        if (!noteExists) mapper.insertNoteLikeChange(noteSuffix, noteId);
        if (!publisherExists) mapper.insertPublisherLikeChange(publisherSuffix, publisherId);

        // Only advertise IDs after their rows commit. A rollback must leave the event retryable.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                if (!noteExists) addToBloom(noteBloomKey, noteId);
                if (!publisherExists) addToBloom(publisherBloomKey, publisherId);
            }
        });
    }

    private boolean existsOrBloomHit(String bloomKey, long id, ExactLookup lookup) {
        List<String> offsets = offsets(id);
        Long hit = redis.execute(BLOOM_CONTAINS, List.of(bloomKey), offsets.toArray(String[]::new));
        if (!Long.valueOf(1L).equals(hit)) return false;
        // Bloom positives may be false positives; confirm against the day's exact table.
        return lookup.exists();
    }

    private void addToBloom(String key, long id) {
        List<String> offsets = offsets(id);
        redis.execute(BLOOM_ADD, List.of(key), offsets.toArray(String[]::new));
    }

    private List<String> offsets(long id) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(Long.toString(id).getBytes(StandardCharsets.UTF_8));
            ByteBuffer buffer = ByteBuffer.wrap(digest);
            long first = Integer.toUnsignedLong(buffer.getInt());
            long second = Integer.toUnsignedLong(buffer.getInt()) | 1L;
            List<String> result = new ArrayList<>(HASH_COUNT);
            for (int i = 0; i < HASH_COUNT; i++) {
                result.add(Long.toString((first + i * second) % BIT_COUNT));
            }
            return result;
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 不可用", impossible);
        }
    }

    @FunctionalInterface
    private interface ExactLookup {
        boolean exists();
    }
}
