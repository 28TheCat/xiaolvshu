ALTER TABLE t_notification
    ADD COLUMN source VARCHAR(32) NULL AFTER event_key,
    ADD COLUMN source_event_id VARCHAR(128) NULL AFTER source;

UPDATE t_notification SET source='legacy', source_event_id=event_key WHERE source IS NULL;

ALTER TABLE t_notification
    MODIFY COLUMN source VARCHAR(32) NOT NULL,
    MODIFY COLUMN source_event_id VARCHAR(128) NOT NULL,
    DROP INDEX uk_notification_recipient_event,
    ADD UNIQUE KEY uk_notification_source_event_recipient (source, source_event_id, recipient_id);
