package com.xiaohongshu.dataalign.service;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.dataalign.constant.TableConstants;
import com.xiaohongshu.dataalign.domain.mapper.NoteLikeIncrementMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Persists today's note and author IDs affected by like changes. */
@Service
public class NoteLikeIncrementPersistence {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private final NoteLikeIncrementMapper mapper;
    private final DailyRedisBloomFilter bloomFilter;
    private final int tableShards;

    public NoteLikeIncrementPersistence(NoteLikeIncrementMapper mapper, DailyRedisBloomFilter bloomFilter,
            @Value("${table.shards}") int tableShards) {
        if (tableShards <= 0) throw new IllegalArgumentException("table.shards 必须大于 0");
        this.mapper = mapper;
        this.bloomFilter = bloomFilter;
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
        if (!bloomFilter.mightContain(bloomKey, id)) return false;
        // Bloom positives may be false positives; confirm against the day's exact table.
        return lookup.exists();
    }

    private void addToBloom(String key, long id) {
        bloomFilter.add(key, id);
    }

    @FunctionalInterface
    private interface ExactLookup {
        boolean exists();
    }
}
