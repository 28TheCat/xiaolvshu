CREATE TABLE IF NOT EXISTS t_relation_event_version (
    follower_id BIGINT NOT NULL,
    followed_id BIGINT NOT NULL,
    event_time BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (follower_id, followed_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS t_relation_inbox (
    event_id VARCHAR(128) NOT NULL PRIMARY KEY,
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
) ENGINE=InnoDB;
