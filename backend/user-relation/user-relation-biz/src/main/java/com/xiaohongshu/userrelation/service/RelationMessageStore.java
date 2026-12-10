package com.xiaohongshu.userrelation.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Inbox and count outbox operations share the relation service's MySQL transaction. */
@Repository
public class RelationMessageStore {
    private final JdbcTemplate jdbc;

    public RelationMessageStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean register(String eventId) {
        try {
            jdbc.update("INSERT INTO t_relation_inbox (event_id) VALUES (?)", eventId);
            return true;
        } catch (DuplicateKeyException duplicate) {
            return false;
        }
    }

    public long lockVersion(long followerId, long followedId) {
        jdbc.update("""
                INSERT INTO t_relation_event_version (follower_id, followed_id) VALUES (?, ?)
                ON DUPLICATE KEY UPDATE event_time = event_time
                """, followerId, followedId);
        return jdbc.queryForObject("""
                SELECT event_time FROM t_relation_event_version
                WHERE follower_id = ? AND followed_id = ? FOR UPDATE
                """, Long.class, followerId, followedId);
    }

    public void advanceVersion(long followerId, long followedId, long eventTime) {
        jdbc.update("""
                UPDATE t_relation_event_version SET event_time = ?
                WHERE follower_id = ? AND followed_id = ?
                """, eventTime, followerId, followedId);
    }

}
