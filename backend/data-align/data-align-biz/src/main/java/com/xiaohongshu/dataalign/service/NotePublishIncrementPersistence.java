package com.xiaohongshu.dataalign.service;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.dataalign.constant.TableConstants;
import com.xiaohongshu.dataalign.domain.mapper.NotePublishIncrementMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Stores each affected note publisher once per business day. */
@Service
public class NotePublishIncrementPersistence {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final NotePublishIncrementMapper mapper;
    private final DailyRedisBloomFilter bloomFilter;
    private final int tableShards;

    public NotePublishIncrementPersistence(NotePublishIncrementMapper mapper, DailyRedisBloomFilter bloomFilter,
            @Value("${table.shards}") int tableShards) {
        if (tableShards <= 0) throw new IllegalArgumentException("table.shards 必须大于 0");
        this.mapper = mapper;
        this.bloomFilter = bloomFilter;
        this.tableShards = tableShards;
    }

    @Transactional(rollbackFor = Exception.class)
    public void persist(long creatorId) {
        if (creatorId <= 0) throw new IllegalArgumentException("creatorId 必须为正数");
        String date = LocalDate.now(BUSINESS_ZONE).format(DATE_FORMAT);
        String suffix = TableConstants.buildTableNameSuffix(date, Math.floorMod(creatorId, tableShards));
        String bloomKey = RedisKeyConstants.buildBloomUserNoteOperateListKey(date);
        boolean exists = bloomFilter.mightContain(bloomKey, creatorId)
                && mapper.existsPublisherChange(suffix, creatorId) > 0;
        if (!exists) mapper.insertPublisherChange(suffix, creatorId);

        // Update the accelerator only after commit; the unique key remains authoritative.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                bloomFilter.add(bloomKey, creatorId);
            }
        });
    }
}
