package com.xiaohongshu.count.service;

import com.xiaohongshu.count.mapper.NoteCommentCountMapper;
import com.xiaohongshu.count.constant.RedisKeyConstants;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/** 从 t_comment 读取一级评论总数，并刷新评论服务共用的 Redis 缓存。 */
@Service
public class NoteCommentCountService {

    private final NoteCommentCountMapper mapper;
    private final StringRedisTemplate redis;

    public NoteCommentCountService(NoteCommentCountMapper mapper, StringRedisTemplate redis) {
        this.mapper = mapper;
        this.redis = redis;
    }

    public void applyComment(String commentId, long noteId) {
        if (commentId == null || commentId.isBlank() || noteId <= 0) {
            throw new IllegalArgumentException("评论计数事件字段无效");
        }
        Long total = mapper.selectTopLevelCommentTotal(noteId);
        if (total == null) {
            throw new IllegalStateException("读取笔记评论总数失败, noteId: " + noteId);
        }
        String key = RedisKeyConstants.buildNoteCommentTotalKey(noteId);
        redis.opsForHash().put(key, RedisKeyConstants.FIELD_COMMENT_TOTAL, total.toString());
        redis.expire(key, ThreadLocalRandom.current().nextLong(60 * 60, 5 * 60 * 60 + 1), TimeUnit.SECONDS);
    }
}
