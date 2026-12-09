-- Store the Cassandra note_content.id UUID in MySQL note metadata.
ALTER TABLE t_note
  ADD COLUMN content_uuid VARCHAR(36) DEFAULT '' COMMENT '笔记内容UUID';

CREATE INDEX idx_t_note_content_uuid ON t_note (content_uuid);
