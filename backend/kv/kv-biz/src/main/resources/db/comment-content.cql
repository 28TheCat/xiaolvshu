CREATE TABLE IF NOT EXISTS comment_content (
    note_id BIGINT,
    year_month TEXT,
    content_id UUID,
    content TEXT,
    PRIMARY KEY ((note_id, year_month), content_id)
);
