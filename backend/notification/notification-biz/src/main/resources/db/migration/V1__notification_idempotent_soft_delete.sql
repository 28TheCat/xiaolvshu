-- Apply once to databases created from the earlier notification.sql schema.
ALTER TABLE t_notification
    ADD COLUMN event_key VARCHAR(128) NULL AFTER title,
    ADD COLUMN read_at DATETIME NULL AFTER create_time,
    ADD COLUMN deleted_at DATETIME NULL AFTER read_at;

UPDATE t_notification SET event_key = CONCAT('legacy:', id) WHERE event_key IS NULL;

ALTER TABLE t_notification
    MODIFY COLUMN event_key VARCHAR(128) NOT NULL,
    DROP INDEX idx_recipient_type_id,
    DROP INDEX idx_recipient_unread_type,
    ADD UNIQUE KEY uk_notification_recipient_event (recipient_id, event_key),
    ADD KEY idx_notification_inbox (recipient_id, type, deleted_at, create_time, id),
    ADD KEY idx_notification_unread (recipient_id, is_read, deleted_at, type);
