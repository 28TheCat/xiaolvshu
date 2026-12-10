CREATE TABLE IF NOT EXISTS t_relation_inbox (
    event_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '已处理的关系事件 ID',
    PRIMARY KEY (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='关系 MQ 消费幂等记录';

CREATE TABLE IF NOT EXISTS t_relation_event_version (
    follower_id BIGINT UNSIGNED NOT NULL COMMENT '关注者用户 ID',
    followed_id BIGINT UNSIGNED NOT NULL COMMENT '被关注用户 ID',
    event_time BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '最后处理的关系事件时间戳（毫秒）',
    PRIMARY KEY (follower_id, followed_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='关系事件版本';

