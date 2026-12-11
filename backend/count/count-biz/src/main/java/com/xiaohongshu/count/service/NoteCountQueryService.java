package com.xiaohongshu.count.service;

import com.xiaohongshu.count.constant.RedisKeyConstants;
import com.xiaohongshu.count.mapper.NoteCommentCountMapper;
import com.xiaohongshu.count.mapper.NoteCountRow;
import com.xiaohongshu.count.model.dto.rsp.FindNoteCountsByIdRspDTO;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.stereotype.Service;

/** 批量优先读取 Redis 笔记计数，缺失字段从 MySQL 回源并补入缓存。 */
@Service
public class NoteCountQueryService {
    private static final List<String> HASH_FIELDS = List.of(
            RedisKeyConstants.FIELD_LIKE_TOTAL,
            RedisKeyConstants.FIELD_COLLECT_TOTAL,
            RedisKeyConstants.FIELD_COMMENT_TOTAL);

    private final StringRedisTemplate redis;
    private final NoteCommentCountMapper mapper;

    public NoteCountQueryService(StringRedisTemplate redis, NoteCommentCountMapper mapper) {
        this.redis = redis;
        this.mapper = mapper;
    }

    public List<FindNoteCountsByIdRspDTO> findByNoteIds(List<Long> noteIds) {
        if (noteIds == null || noteIds.isEmpty()) return List.of();
        List<Long> ids = List.copyOf(new LinkedHashSet<>(noteIds));
        List<String> keys = ids.stream().map(RedisKeyConstants::buildNoteCommentTotalKey).toList();
        List<Object> redisHashes = readHashes(keys);
        List<Object> liveLikes = readLiveLikes(ids);

        Map<Long, MutableCounts> countsById = new HashMap<>();
        Set<Long> needDatabase = new LinkedHashSet<>();
        for (int i = 0; i < ids.size(); i++) {
            Long id = ids.get(i);
            List<?> hash = i < redisHashes.size() && redisHashes.get(i) instanceof List<?> values
                    ? values : Arrays.asList(null, null, null);
            Long like = parseCount(i < liveLikes.size() ? liveLikes.get(i) : null);
            Long collect = parseCount(hash.size() > 1 ? hash.get(1) : null);
            Long comment = parseCount(hash.size() > 2 ? hash.get(2) : null);
            // 点赞消费者使用独立实时计数键，优先级高于 Hash 中的回源快照。
            if (like == null) like = parseCount(hash.isEmpty() ? null : hash.get(0));
            countsById.put(id, new MutableCounts(like, collect, comment));
            if (like == null || collect == null || comment == null) needDatabase.add(id);
        }

        if (!needDatabase.isEmpty()) {
            Map<Long, NoteCountRow> databaseCounts = new HashMap<>();
            for (NoteCountRow row : mapper.selectNoteCountsByIds(new ArrayList<>(needDatabase))) {
                databaseCounts.put(row.getNoteId(), row);
            }
            for (Long id : needDatabase) {
                MutableCounts counts = countsById.get(id);
                NoteCountRow db = databaseCounts.get(id);
                if (db == null) db = new NoteCountRow(id, 0L, 0L, 0L);
                if (counts.like == null) counts.like = nonNegative(db.getLikeTotal());
                if (counts.collect == null) counts.collect = nonNegative(db.getCollectTotal());
                if (counts.comment == null) counts.comment = nonNegative(db.getCommentTotal());
            }
            writeMissingHashFields(ids, countsById, redisHashes);
        }

        return noteIds.stream().map(id -> {
            MutableCounts c = countsById.get(id);
            return new FindNoteCountsByIdRspDTO(id, c.like, c.collect, c.comment);
        }).toList();
    }

    private List<Object> readHashes(List<String> keys) {
        return redis.executePipelined(new SessionCallback<>() {
            @Override
            @SuppressWarnings({"rawtypes", "unchecked"})
            public Object execute(RedisOperations operations) {
                for (String key : keys) operations.opsForHash().multiGet(key, HASH_FIELDS);
                return null;
            }
        });
    }

    private List<Object> readLiveLikes(List<Long> ids) {
        return redis.executePipelined(new SessionCallback<>() {
            @Override
            @SuppressWarnings({"rawtypes", "unchecked"})
            public Object execute(RedisOperations operations) {
                for (Long id : ids) operations.opsForValue().get("count:note:like:" + id);
                return null;
            }
        });
    }

    private void writeMissingHashFields(List<Long> ids, Map<Long, MutableCounts> counts, List<Object> oldHashes) {
        redis.executePipelined(new SessionCallback<>() {
            @Override
            @SuppressWarnings({"rawtypes", "unchecked"})
            public Object execute(RedisOperations operations) {
                for (int i = 0; i < ids.size(); i++) {
                    Long id = ids.get(i);
                    MutableCounts value = counts.get(id);
                    List<?> old = i < oldHashes.size() && oldHashes.get(i) instanceof List<?> fields
                            ? fields : Arrays.asList(null, null, null);
                    Map<String, String> missing = new HashMap<>();
                    if (fieldMissing(old, 0)) missing.put(HASH_FIELDS.get(0), value.like.toString());
                    if (fieldMissing(old, 1)) missing.put(HASH_FIELDS.get(1), value.collect.toString());
                    if (fieldMissing(old, 2)) missing.put(HASH_FIELDS.get(2), value.comment.toString());
                    if (!missing.isEmpty()) {
                        String key = RedisKeyConstants.buildNoteCommentTotalKey(id);
                        operations.opsForHash().putAll(key, missing);
                        long ttl = ThreadLocalRandom.current().nextLong(60 * 60L, 2 * 60 * 60L);
                        operations.expire(key, ttl, TimeUnit.SECONDS);
                    }
                }
                return null;
            }
        });
    }

    private static boolean fieldMissing(List<?> values, int index) {
        return values.size() <= index || parseCount(values.get(index)) == null;
    }

    private static Long parseCount(Object value) {
        if (value == null) return null;
        try {
            long count = Long.parseLong(value.toString());
            return count >= 0 ? count : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static Long nonNegative(Long value) {
        long count = Objects.requireNonNullElse(value, 0L);
        return Math.max(count, 0L);
    }

    private static final class MutableCounts {
        private Long like;
        private Long collect;
        private Long comment;

        private MutableCounts(Long like, Long collect, Long comment) {
            this.like = like;
            this.collect = collect;
            this.comment = comment;
        }
    }
}
