package com.xiaohongshu.dataalign.service;

import com.xiaohongshu.dataalign.constant.TableConstants;
import com.xiaohongshu.dataalign.domain.mapper.CreateTableMapper;
import com.xiaohongshu.dataalign.domain.mapper.UserRelationCountIncrementMapper;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Stores affected IDs in the relation increment tables for the event date. */
@Service
public class UserRelationCountIncrementPersistence {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuuMMdd").withZone(TableConstants.BUSINESS_ZONE);

    private final UserRelationCountIncrementMapper mapper;
    private final CreateTableMapper createTableMapper;
    private final int tableShards;

    public UserRelationCountIncrementPersistence(UserRelationCountIncrementMapper mapper,
            CreateTableMapper createTableMapper, @Value("${table.shards}") int tableShards) {
        if (tableShards <= 0) {
            throw new IllegalArgumentException("table.shards 必须大于 0");
        }
        this.mapper = mapper;
        this.createTableMapper = createTableMapper;
        this.tableShards = tableShards;
    }

    @Transactional
    public void persist(long followerId, long followedId, long eventTime) {
        String date = eventDate(eventTime);
        mapper.insertFollowingCountChanges(suffix(date, followerId), List.of(followerId));
        mapper.insertFansCountChanges(suffix(date, followedId), List.of(followedId));
    }

    public void ensureTables(long followerId, long followedId, long eventTime) {
        String date = eventDate(eventTime);
        createTableMapper.createDataAlignFollowingCountTempTable(suffix(date, followerId));
        createTableMapper.createDataAlignFansCountTempTable(suffix(date, followedId));
    }

    private static String eventDate(long eventTime) {
        String date = DATE_FORMAT.format(Instant.ofEpochMilli(eventTime));
        if (!date.matches("[0-9]{8}")) {
            throw new IllegalArgumentException("关注/取关事件日期超出支持范围");
        }
        return date;
    }

    private String suffix(String date, long userId) {
        return TableConstants.buildTableNameSuffix(date, Math.floorMod(userId, tableShards));
    }
}
