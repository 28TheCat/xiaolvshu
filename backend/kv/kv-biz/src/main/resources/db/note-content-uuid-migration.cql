-- Note bodies live in Cassandra; t_note.content_uuid stores this row's id.
CREATE TABLE IF NOT EXISTS xiaohongshu_kv.note_content (
    id uuid PRIMARY KEY,
    content text
);
