package com.xiaohongshu.comment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import com.xiaohongshu.comment.mapper.TCommentLikeMapper;
import com.xiaohongshu.comment.mapper.TCommentMapper;
import com.xiaohongshu.comment.model.dto.CommentLikeEvent;
import com.xiaohongshu.comment.retry.SendMqRetryHelper;
import com.xiaohongshu.comment.service.CommentLikePersistenceService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

class CommentLikeSequencePersistenceTest {
    @Test
    void olderLikeCannotRestoreAnUnlikeAcrossTransactions() throws Exception {
        var dataSource = new DriverManagerDataSource("jdbc:h2:mem:" + UUID.randomUUID()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        var sql = new JdbcTemplate(dataSource);
        sql.execute("""
                CREATE TABLE t_comment (
                    id BIGINT PRIMARY KEY, user_id BIGINT, note_id BIGINT, level TINYINT,
                    parent_id BIGINT, like_total BIGINT, heat DECIMAL(10, 2) DEFAULT 0
                )
                """);
        sql.execute("""
                CREATE TABLE t_comment_like (
                    user_id BIGINT, comment_id BIGINT, create_time TIMESTAMP,
                    PRIMARY KEY (user_id, comment_id)
                )
                """);
        sql.execute("""
                CREATE TABLE t_comment_like_event_state (
                    comment_id BIGINT NOT NULL,
                    user_id BIGINT NOT NULL,
                    last_sequence BIGINT NOT NULL,
                    PRIMARY KEY (comment_id, user_id)
                )
                """);
        sql.update("INSERT INTO t_comment VALUES (1, 2, 3, 0, 0, 0, 0)");

        var factory = new SqlSessionFactoryBean();
        factory.setDataSource(dataSource);
        factory.setMapperLocations(new ClassPathResource("mapper/TCommentMapper.xml"),
                new ClassPathResource("mapper/TCommentLikeMapper.xml"));
        var session = new SqlSessionTemplate(factory.getObject());
        var service = new CommentLikePersistenceService(session.getMapper(TCommentLikeMapper.class),
                session.getMapper(TCommentMapper.class), mock(StringRedisTemplate.class),
                new StaticListableBeanFactory().getBeanProvider(SendMqRetryHelper.class));
        var tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        var oldLike = event(CommentLikeEvent.Action.LIKE, 10);
        var unlike = event(CommentLikeEvent.Action.UNLIKE, 11);

        tx.executeWithoutResult(status -> service.applyBatch(List.of(oldLike)));
        assertState(sql, 1, 10);
        tx.executeWithoutResult(status -> service.applyBatch(List.of(unlike)));
        assertState(sql, 0, 11);
        tx.executeWithoutResult(status -> service.applyBatch(List.of(oldLike)));
        assertState(sql, 0, 11);

        // Out-of-order events in one batch must also preserve the newest sequence.
        tx.executeWithoutResult(status -> service.applyBatch(List.of(
                event(CommentLikeEvent.Action.LIKE, 13), event(CommentLikeEvent.Action.UNLIKE, 12))));
        assertState(sql, 1, 13);
        tx.executeWithoutResult(status -> service.applyBatch(List.of(
                event(CommentLikeEvent.Action.UNLIKE, 0), event(CommentLikeEvent.Action.UNLIKE, 13))));
        assertState(sql, 1, 13);
    }

    private static CommentLikeEvent event(CommentLikeEvent.Action action, long sequence) {
        return new CommentLikeEvent(UUID.randomUUID(), 2, 1, action, 1, sequence);
    }

    private static void assertState(JdbcTemplate sql, long likes, long sequence) {
        assertEquals(likes, sql.queryForObject("SELECT COUNT(*) FROM t_comment_like", Long.class));
        assertEquals(likes, sql.queryForObject("SELECT like_total FROM t_comment WHERE id = 1", Long.class));
        assertEquals((double) likes, sql.queryForObject("SELECT heat FROM t_comment WHERE id = 1",
                java.math.BigDecimal.class).doubleValue());
        assertEquals(sequence, sql.queryForObject("SELECT last_sequence FROM t_comment_like_event_state"
                + " WHERE comment_id = 1 AND user_id = 2", Long.class));
    }
}
