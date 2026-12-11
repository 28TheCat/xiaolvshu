package com.xiaohongshu.comment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.comment.constant.MQConstants;
import com.xiaohongshu.comment.constant.RedisKeyConstants;
import com.xiaohongshu.comment.mapper.TCommentLikeMapper;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.model.dataobject.TComment;
import com.xiaohongshu.comment.model.dto.CommentLikeEvent;
import com.xiaohongshu.comment.service.CommentService;
import com.xiaohongshu.comment.service.impl.CommentServiceImpl;
import com.xiaohongshu.common.UserContext;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.common.message.Message;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

/** Opt-in integration test against the configured live MySQL, Redis, and RocketMQ services. */
@SpringBootTest(classes = CommentServiceApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnabledIfSystemProperty(named = "realRedisMq", matches = "true")
class CommentLikeRedisMqIntegrationTest {

    private static final long TEST_USER_ID = 8_000_000_000_000_000L
            + Math.floorMod(System.nanoTime(), 100_000_000_000L);

    @Autowired private CommentService commentService;
    @Autowired private TCommentMapper commentMapper;
    @Autowired private TCommentLikeMapper commentLikeMapper;
    @Autowired private StringRedisTemplate redis;
    @Autowired private DefaultMQProducer producer;
    @Autowired private ObjectMapper json;
    @Autowired private JdbcTemplate jdbc;

    private Long testCommentId;
    private Long markerCommentId;

    @AfterEach
    void cleanUp() {
        UserContext.clear();
        if (testCommentId == null) return;
        List<Long> ids = markerCommentId == null ? List.of(testCommentId) : List.of(testCommentId, markerCommentId);
        commentLikeMapper.deleteByCommentIds(ids);
        ids.forEach(id -> {
            jdbc.update("DELETE FROM t_comment_like_event_state WHERE comment_id = ?", id);
            commentMapper.deleteByPrimaryKey(id);
        });
        redis.delete(List.of(
                RedisKeyConstants.buildUserCommentLikeKey(TEST_USER_ID),
                RedisKeyConstants.buildUserCommentLikeLoadedKey(TEST_USER_ID),
                RedisKeyConstants.buildUserCommentLikeLoadLockKey(TEST_USER_ID),
                RedisKeyConstants.buildBloomUserCommentLikeKey(TEST_USER_ID),
                RedisKeyConstants.buildCountCommentKey(testCommentId),
                RedisKeyConstants.buildCommentDetailKey(testCommentId)));
        removeTestEventsFromOutbox();
        CommentServiceImpl.invalidateLocalCommentCache(testCommentId);
    }

    @Test
    void oldLikeReplayAfterUnlikeDoesNotRestoreRelationOrCount() throws Exception {
        testCommentId = 8_000_000_000_000_000_000L
                + Math.floorMod(System.nanoTime(), 100_000_000_000L);
        markerCommentId = testCommentId + 1;
        insertComment(testCommentId);
        insertComment(markerCommentId);

        UserContext.setUserId(TEST_USER_ID);
        commentService.likeComment(testCommentId);
        await(() -> lastSequence(testCommentId) != null);
        long likeSequence = lastSequence(testCommentId);
        assertTrue(commentLikeMapper.existsByUserIdAndCommentId(TEST_USER_ID, testCommentId));
        assertEquals(1L, commentMapper.selectByPrimaryKey(testCommentId).getLikeTotal());

        commentService.unlikeComment(testCommentId);
        await(() -> lastSequence(testCommentId) > likeSequence);
        long unlikeSequence = lastSequence(testCommentId);
        assertFalse(commentLikeMapper.existsByUserIdAndCommentId(TEST_USER_ID, testCommentId));
        assertEquals(0L, commentMapper.selectByPrimaryKey(testCommentId).getLikeTotal());

        var replay = new CommentLikeEvent(UUID.randomUUID(), TEST_USER_ID, testCommentId,
                CommentLikeEvent.Action.LIKE, System.currentTimeMillis(), likeSequence);
        var message = new Message(MQConstants.TOPIC_COMMENT_LIKE_UNLIKE, MQConstants.TAG_LIKE,
                json.writeValueAsBytes(replay));
        var sent = producer.send(message, (queues, msg, key) ->
                queues.get(Math.floorMod(key.toString().hashCode(), queues.size())),
                Long.toString(TEST_USER_ID), 3000L);
        assertEquals(SendStatus.SEND_OK, sent.getSendStatus());
        // The marker uses the same user and queue. Its commit proves the earlier replay was consumed.
        commentService.likeComment(markerCommentId);
        await(() -> lastSequence(markerCommentId) != null);

        assertEquals(unlikeSequence, lastSequence(testCommentId));
        assertFalse(commentLikeMapper.existsByUserIdAndCommentId(TEST_USER_ID, testCommentId));
        assertEquals(0L, commentMapper.selectByPrimaryKey(testCommentId).getLikeTotal());
    }

    private Long lastSequence(long commentId) {
        return jdbc.query("SELECT last_sequence FROM t_comment_like_event_state WHERE comment_id = ? AND user_id = ?",
                (rs, row) -> rs.getLong(1), commentId, TEST_USER_ID).stream().findFirst().orElse(null);
    }

    private void insertComment(long id) {
        TComment testComment = new TComment();
        testComment.setId(id);
        testComment.setNoteId(8_000_000_000_000_001L);
        testComment.setUserId(TEST_USER_ID);
        testComment.setContentUuid("");
        testComment.setIsContentEmpty(true);
        testComment.setImageUrl("");
        testComment.setLevel((byte) 0);
        testComment.setReplyTotal(0L);
        testComment.setLikeTotal(0L);
        testComment.setParentId(0L);
        testComment.setReplyCommentId(0L);
        testComment.setReplyUserId(0L);
        testComment.setIsTop((byte) 0);
        testComment.setCreateTime(LocalDateTime.now());
        testComment.setUpdateTime(LocalDateTime.now());
        commentMapper.insertSelective(testComment);
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + java.time.Duration.ofSeconds(30).toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) return;
            Thread.sleep(200L);
        }
        fail("Timed out waiting for the RocketMQ consumer to persist the operation");
    }

    private void removeTestEventsFromOutbox() {
        var events = redis.opsForZSet().range(RedisKeyConstants.COMMENT_LIKE_OUTBOX_KEY, 0, -1);
        if (events == null) return;
        String userId = "\"userId\":" + TEST_USER_ID;
        events.stream().filter(event -> event.contains(userId))
                .forEach(event -> redis.opsForZSet().remove(RedisKeyConstants.COMMENT_LIKE_OUTBOX_KEY, event));
    }
}
