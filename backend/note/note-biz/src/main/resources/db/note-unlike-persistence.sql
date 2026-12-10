CREATE TABLE IF NOT EXISTS t_note_like (
    user_id BIGINT NOT NULL,
    note_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, note_id),
    KEY idx_note_like_note_id (note_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS t_note_like_count (
    note_id BIGINT NOT NULL,
    like_total BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (note_id)
) ENGINE=InnoDB;

