-- Inverse index of t_following, written by the user-relation MQ consumer.
CREATE TABLE IF NOT EXISTS t_follower (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键 ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '粉丝所属用户 ID',
    follower_user_id BIGINT UNSIGNED NOT NULL COMMENT '粉丝用户 ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关注时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id_follower_user_id (user_id, follower_user_id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户粉丝关系';
