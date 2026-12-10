-- Full snapshot of note documents. Counts are aggregated from their source
-- tables because this schema has no t_note_count table or shared change time.
SELECT
    n.id,
    n.title,
    n.topic_name AS topic,
    n.`type`,
    NULLIF(SUBSTRING_INDEX(n.img_uris, ',', 1), '') AS cover,
    DATE_FORMAT(n.create_time, '%Y-%m-%d %H:%i:%s') AS create_time,
    DATE_FORMAT(n.update_time, '%Y-%m-%d %H:%i:%s') AS update_time,
    u.nickname AS creator_nickname,
    u.avatar AS creator_avatar,
    COALESCE(l.like_total, 0) AS like_total,
    COALESCE(c.collect_total, 0) AS collect_total,
    COALESCE(cm.comment_total, 0) AS comment_total,
    CASE WHEN n.visible = 0 AND n.`status` = 1 AND COALESCE(u.is_deleted, 0) = 0
         THEN 'index' ELSE 'delete' END AS sync_action
FROM t_note n
LEFT JOIN t_user u ON u.id = n.creator_id
LEFT JOIN (
    SELECT note_id, COUNT(*) AS like_total
    FROM t_note_like
    WHERE status = 0
    GROUP BY note_id
) l ON l.note_id = n.id
LEFT JOIN (
    SELECT note_id, COUNT(*) AS collect_total
    FROM t_note_collection
    WHERE status = 0
    GROUP BY note_id
) c ON c.note_id = n.id
LEFT JOIN (
    SELECT note_id, COUNT(*) AS comment_total
    FROM t_comment
    GROUP BY note_id
) cm ON cm.note_id = n.id
ORDER BY n.id;
