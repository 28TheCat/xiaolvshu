package com.xiaohongshu.search.job;

import com.xiaohongshu.search.service.SearchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Periodically repairs denormalized engagement counts in the Elasticsearch search indices. */
@Component
public class SearchCountRefreshJob {

    private static final Logger log = LoggerFactory.getLogger(SearchCountRefreshJob.class);

    private static final String NOTE_COUNTS_SQL = """
            SELECT n.id,
                   COALESCE(l.like_total, 0) AS like_total,
                   COALESCE(c.collect_total, 0) AS collect_total,
                   COALESCE(cm.comment_total, 0) AS comment_total
            FROM t_note n
            LEFT JOIN t_note_like_count l ON l.note_id = n.id
            LEFT JOIN (
                SELECT note_id, COUNT(*) AS collect_total
                FROM t_note_collection
                WHERE status = 0
                GROUP BY note_id
            ) c ON c.note_id = n.id
            LEFT JOIN (
                SELECT note_id, COUNT(*) AS comment_total
                FROM t_comment
                GROUP BY note_id
            ) cm ON cm.note_id = n.id
            WHERE n.`status` = 1 AND n.visible = 0
            """;

    private static final String USER_COUNTS_SQL = """
            SELECT u.id,
                   COALESCE(n.note_total, 0) AS note_total,
                   COALESCE(c.fans_total, 0) AS fans_total
            FROM t_user u
            LEFT JOIN t_user_count c ON c.user_id = u.id
            LEFT JOIN (
                SELECT creator_id, COUNT(*) AS note_total
                FROM t_note
                WHERE `status` = 1 AND visible = 0
                GROUP BY creator_id
            ) n ON n.creator_id = u.id
            WHERE u.status = 0 AND u.is_deleted = 0
            """;

    private final JdbcTemplate jdbcTemplate;
    private final SearchService searchService;

    public SearchCountRefreshJob(JdbcTemplate jdbcTemplate, SearchService searchService) {
        this.jdbcTemplate = jdbcTemplate;
        this.searchService = searchService;
    }

    @Scheduled(cron = "${search.counts.refresh-cron:0 */10 * * * *}")
    public void refreshCounts() {
        refreshNoteCounts();
        refreshUserCounts();
    }

    private void refreshNoteCounts() {
        try {
            int[] updated = {0};
            jdbcTemplate.query(NOTE_COUNTS_SQL, resultSet -> {
                while (resultSet.next()) {
                    searchService.updateNoteCounts(resultSet.getString("id"),
                            nonNegativeInt(resultSet.getLong("like_total")),
                            nonNegativeInt(resultSet.getLong("collect_total")),
                            nonNegativeInt(resultSet.getLong("comment_total")));
                    updated[0]++;
                }
            });
            log.info("Refreshed ES note engagement counts from MySQL for {} public notes", updated[0]);
        } catch (Exception exception) {
            log.error("Failed to refresh ES note engagement counts from MySQL", exception);
        }
    }

    private void refreshUserCounts() {
        try {
            int[] updated = {0};
            jdbcTemplate.query(USER_COUNTS_SQL, resultSet -> {
                while (resultSet.next()) {
                    searchService.updateUserCounts(resultSet.getString("id"),
                            nonNegativeInt(resultSet.getLong("note_total")),
                            nonNegativeInt(resultSet.getLong("fans_total")));
                    updated[0]++;
                }
            });
            log.info("Refreshed ES user note and fan counts from MySQL for {} active users", updated[0]);
        } catch (Exception exception) {
            log.error("Failed to refresh ES user counts from MySQL", exception);
        }
    }

    private int nonNegativeInt(long value) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, value));
    }
}
