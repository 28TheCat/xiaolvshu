-- Apply to the comment database before deploying the note-author notification path.
ALTER TABLE t_comment ADD COLUMN note_author_id BIGINT NULL AFTER note_id;
