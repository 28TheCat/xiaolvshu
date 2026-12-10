package com.xiaohongshu.dataalign.service;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.dataalign.constant.TableConstants;
import com.xiaohongshu.dataalign.domain.mapper.NotePublishIncrementMapper;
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

/** Stores each affected note publisher once per business day. */
@Service
public class NotePublishIncrementPersistence {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final long BIT_COUNT = 1L << 26;
    private static final int HASH_COUNT = 7;
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DefaultRedisScript<Long> BLOOM_CONTAINS = new DefaultRedisScript<>(
            "for i = 1, #ARGV do if redis.call('GETBIT', KEYS[1], ARGV[i]) == 0 then return 0 end end; return 1", Long.class);
    private static final DefaultRedisScript<Long> BLOOM_ADD = new DefaultRedisScript<>(
            "for i = 1, #ARGV do redis.call('SETBIT', KEYS[1], ARGV[i], 1) end; redis.call('EXPIRE', KEYS[1], 259200); return 1", Long.class);

    private final NotePublishIncrementMapper mapper;
    private final StringRedisTemplate redis;
    private final int tableShards;

    public NotePublishIncrementPersistence(NotePublishIncrementMapper mapper, StringRedisTemplate redis,
            @Value("${table.shards}") int tableShards) {
        if (tableShards <= 0) throw new IllegalArgumentException("table.shards 必须大于 0");
        this.mapper = mapper;
        this.redis = redis;
        this.tableShards = tableShards;
    }

    @Transactional(rollbackFor = Exception.class)
    public void persist(long creatorId) {
        if (creatorId <= 0) throw new IllegalArgumentException("creatorId 必须为正数");
        String date = LocalDate.now(BUSINESS_ZONE).format(DATE_FORMAT);
        String suffix = TableConstants.buildTableNameSuffix(date, Math.floorMod(creatorId, tableShards));
        String bloomKey = RedisKeyConstants.buildBloomUserNoteOperateListKey(date);
        boolean exists = bloomMayContain(bloomKey, creatorId)
                && mapper.existsPublisherChange(suffix, creatorId) > 0;
        if (!exists) mapper.insertPublisherChange(suffix, creatorId);

        // Update the accelerator only after commit; the unique key remains authoritative.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                addToBloom(bloomKey, creatorId);
            }
        });
    }

    private boolean bloomMayContain(String key, long id) {
        Long hit = redis.execute(BLOOM_CONTAINS, List.of(key), offsets(id).toArray(String[]::new));
        return Long.valueOf(1L).equals(hit);
    }

    private void addToBloom(String key, long id) {
        redis.execute(BLOOM_ADD, List.of(key), offsets(id).toArray(String[]::new));
    }

    private List<String> offsets(long id) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(Long.toString(id).getBytes(StandardCharsets.UTF_8));
            ByteBuffer buffer = ByteBuffer.wrap(digest);
            long first = Integer.toUnsignedLong(buffer.getInt());
            long second = Integer.toUnsignedLong(buffer.getInt()) | 1L;
            List<String> result = new ArrayList<>(HASH_COUNT);
            for (int i = 0; i < HASH_COUNT; i++) result.add(Long.toString((first + i * second) % BIT_COUNT));
            return result;
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 不可用", impossible);
        }
    }
}
