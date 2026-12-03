-- One-time migration for the legacy schema where role_code and a nullable
-- role_key column exist.
ALTER TABLE t_role
  ADD COLUMN status TINYINT NOT NULL DEFAULT 0,
  ADD COLUMN sort INT UNSIGNED NOT NULL DEFAULT 0,
  ADD COLUMN remark VARCHAR(255) COLLATE utf8mb4_unicode_ci NULL,
  ADD COLUMN create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ADD COLUMN update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  ADD COLUMN is_deleted BIT(1) NOT NULL DEFAULT b'0';

UPDATE t_role SET role_key = role_code WHERE role_key IS NULL OR role_key = '';

ALTER TABLE t_role
  MODIFY COLUMN role_name VARCHAR(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  MODIFY COLUMN role_key VARCHAR(32) COLLATE utf8mb4_unicode_ci NOT NULL,
  ADD UNIQUE KEY uk_role_key (role_key);

ALTER TABLE t_role
  DROP INDEX role_code,
  DROP COLUMN role_code;
