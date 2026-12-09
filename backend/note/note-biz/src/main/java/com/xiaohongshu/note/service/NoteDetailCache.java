package com.xiaohongshu.note.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.xiaohongshu.note.model.vo.FindNoteDetailRspVO;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** 笔记详情的 Redis 与进程内两级缓存。 */
@Component
public class NoteDetailCache {
    private static final Logger log = LoggerFactory.getLogger(NoteDetailCache.class);
    private static final String KEY_PREFIX = "note:detail:";
    private static final Duration TTL = Duration.ofMinutes(10);
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final Cache<Long, FindNoteDetailRspVO> local = Caffeine.newBuilder()
            .maximumSize(10_000).expireAfterWrite(TTL).build();

    public NoteDetailCache(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public FindNoteDetailRspVO get(long noteId) {
        FindNoteDetailRspVO cached = local.getIfPresent(noteId);
        if (cached != null) return cached;
        try {
            String value = redis.opsForValue().get(key(noteId));
            if (value == null) return null;
            cached = objectMapper.readValue(value, FindNoteDetailRspVO.class);
            local.put(noteId, cached);
            return cached;
        } catch (RuntimeException | JsonProcessingException exception) {
            log.warn("读取笔记详情缓存失败，noteId={}", noteId, exception);
            return null;
        }
    }

    public void put(long noteId, FindNoteDetailRspVO value) {
        local.put(noteId, value);
        try {
            redis.opsForValue().set(key(noteId), objectMapper.writeValueAsString(value), TTL);
        } catch (RuntimeException | JsonProcessingException exception) {
            log.warn("写入笔记详情缓存失败，noteId={}", noteId, exception);
        }
    }

    /** 缓存失效失败时抛出异常，让调用方回滚笔记元数据事务。 */
    public void evict(long noteId) {
        evictLocal(noteId);
        redis.delete(key(noteId));
    }

    /** Clear only the current process's entry; use after a cache invalidation broadcast. */
    public void evictLocal(long noteId) {
        local.invalidate(noteId);
    }

    /** Delete only the shared Redis entry; local entries are cleared by the broadcast consumer. */
    public void evictRedis(long noteId) {
        redis.delete(key(noteId));
    }

    private static String key(long noteId) {
        return KEY_PREFIX + noteId;
    }
}
