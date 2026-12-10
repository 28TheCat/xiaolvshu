-- Full snapshot of users and their materialized counts.
-- xiaohashu_id is kept to match the existing Elasticsearch mapping.
SELECT
    u.id,
    u.nickname,
    u.avatar,
    u.xiaohongshu_id AS xiaohashu_id,
    COALESCE(uc.note_total, 0) AS note_total,
    COALESCE(uc.fans_total, 0) AS fans_total,
    CASE WHEN u.`status` = 0 AND u.is_deleted = 0
         THEN 'index' ELSE 'delete' END AS sync_action
FROM t_user u
LEFT JOIN t_user_count uc ON uc.user_id = u.id
ORDER BY u.id;
