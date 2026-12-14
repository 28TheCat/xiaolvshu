-- Apply once before deploying the new note service.
ALTER TABLE t_note ADD COLUMN content_version_uuid VARCHAR(36) NULL;
CREATE TABLE IF NOT EXISTS t_note_content_gc (
    uuid CHAR(36) NOT NULL PRIMARY KEY,
    retry_at DATETIME(3) NOT NULL DEFAULT (CURRENT_TIMESTAMP(3) + INTERVAL 5 MINUTE),
    attempts INT NOT NULL DEFAULT 0,
    KEY idx_content_gc_due (retry_at)
) ENGINE=InnoDB;
