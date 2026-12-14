CREATE TABLE IF NOT EXISTS t_notification_outbox (
  id BIGINT NOT NULL AUTO_INCREMENT, source VARCHAR(32) NOT NULL, event_id VARCHAR(128) NOT NULL,
  recipient_id BIGINT NOT NULL, body JSON NOT NULL, create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id), UNIQUE KEY uk_notification_outbox (source,event_id,recipient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS t_note_mention (
  note_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (note_id, user_id),
  KEY idx_note_mention_user (user_id, note_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
