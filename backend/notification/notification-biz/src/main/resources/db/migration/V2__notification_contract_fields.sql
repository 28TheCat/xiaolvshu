-- Apply once to databases already upgraded through V1.
ALTER TABLE t_notification
    ADD COLUMN category VARCHAR(16) NULL AFTER type,
    ADD COLUMN target_id BIGINT NULL AFTER category,
    ADD COLUMN comment_id BIGINT NULL AFTER target_id;

UPDATE t_notification
SET category = CASE
    WHEN type IN (1, 5, 8) THEN 'comments'
    WHEN type = 2 THEN 'likes'
    WHEN type = 3 THEN 'follows'
    WHEN type = 4 THEN 'collections'
    ELSE 'comments'
END
WHERE category IS NULL;

ALTER TABLE t_notification
    MODIFY COLUMN category VARCHAR(16) NOT NULL,
    DROP INDEX idx_notification_inbox,
    DROP INDEX idx_notification_unread,
    ADD KEY idx_notification_inbox (recipient_id, category, create_time, id),
    ADD KEY idx_notification_unread (recipient_id, is_read, deleted_at, category);
