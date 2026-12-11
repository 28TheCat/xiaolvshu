CREATE TABLE IF NOT EXISTS t_notification (
  id BIGINT NOT NULL AUTO_INCREMENT,
  recipient_id BIGINT NOT NULL,
  sender_id BIGINT NULL,
  type SMALLINT NOT NULL COMMENT '1评论 2点赞 3关注 4收藏 5回复评论 8笔记@，其余值可扩展',
  category VARCHAR(16) NOT NULL COMMENT 'comments/likes/collections/follows',
  target_id BIGINT NULL COMMENT '关联笔记内部ID',
  comment_id BIGINT NULL COMMENT '关联评论内部ID',
  title VARCHAR(255) NOT NULL,
  event_key VARCHAR(128) NOT NULL,
  source VARCHAR(32) NOT NULL,
  source_event_id VARCHAR(128) NOT NULL,
  payload JSON NOT NULL,
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  read_at DATETIME NULL,
  deleted_at DATETIME NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_notification_source_event_recipient (source, source_event_id, recipient_id),
  KEY idx_notification_inbox (recipient_id, category, create_time, id),
  KEY idx_notification_unread (recipient_id, is_read, deleted_at, category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS t_notification_outbox (
  id BIGINT NOT NULL AUTO_INCREMENT, source VARCHAR(32) NOT NULL, event_id VARCHAR(128) NOT NULL,
  recipient_id BIGINT NOT NULL, body JSON NOT NULL, create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id), UNIQUE KEY uk_notification_outbox (source,event_id,recipient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
