# Notification service

通知服务统一保存评论、点赞、关注、收藏通知。`notification-api` 是服务间写入契约，`notification-biz` 提供 HTTP 查询和变更接口。

## 初始化与升级

新数据库执行 [`notification.sql`](notification-biz/src/main/resources/db/notification.sql)。已有旧版数据库按顺序执行 `migration/V1__notification_idempotent_soft_delete.sql`、`migration/V2__notification_contract_fields.sql`、`migration/V3__notification_source_event_idempotency.sql`。服务默认端口 `8092`，可用 `NOTIFICATION_PORT`、`NOTIFICATION_DB_URL`、`NOTIFICATION_DB_USERNAME`、`NOTIFICATION_DB_PASSWORD` 配置。

## 对外接口契约

网关转发 `/api/notifications/**` 并剥除 `/api`。沿用网关登录鉴权和可信用户 ID 头；通知服务从当前 Sa-Token 登录态取收件人 ID。任何用户数据读取或变更都必须带 `recipient_id = 当前登录用户`。

| 方法与路径 | 请求 | `data` 内容 |
| --- | --- | --- |
| `GET /notifications/{comments\|likes\|collections\|follows}` | `page`（默认 1）、`limit`（默认 20，最大 100） | `{ notifications: [...] }`，按 `created_at DESC, id DESC` |
| `GET /notifications/unread-count` | — | `{ count: number }` |
| `GET /notifications/unread-count-by-type` | — | `{ comments, likes, collections, follows, total }` |
| `PUT /notifications/{id}/read` | — | 成功响应；重复调用幂等 |
| `PUT /notifications/read-all` | — | 成功响应；重复调用幂等 |
| `DELETE /notifications/{id}` | — | 成功响应；软删除且重复调用幂等 |

列表 DTO 字段：`id`、`from_user_id`、`from_user_auto_id`、`type`、`title`、`created_at`、`is_read`、`target_id`、`comment_id`，以及前端展示需要的 `from_nickname`、`from_avatar`、`from_verified`、`post_image`、`post_author_id`、`comment_content`、`comment_is_liked`、`comment_like_count`、`parent_comment_content`、`target_type`、`follow_count`、`fans_count`。不适用或关联内容已删除时字段可以为 `null`。`type` 必须为整数；`is_read` 必须为整数 `0` 或 `1`。`type=5` 表示回复。所有内部 BIGINT ID（通知、用户自增、笔记、评论及作者）在 JSON 中一律用十进制字符串，避免 JavaScript 精度丢失。`from_user_id` 是资料页使用的业务 ID，`from_user_auto_id` 是业务接口使用的内部用户 ID。

通知表以 `recipient_id`、`sender_id`、`target_id`、`comment_id` 保存内部 ID；`category` 取四类列表名，`type` 保留前端事件编码（1 评论、2 点赞、3 关注、4 收藏、5 回复、8 笔记提及）。`create_time` 是事件发生时间，对外映射为 `created_at`。收件箱索引为 `(recipient_id, category, create_time, id)`；未读查询索引为 `(recipient_id, is_read, deleted_at, category)`。列表和未读统计排除 `deleted_at IS NOT NULL` 的记录。唯一事件键确保消息重投不重复插入；已删除的事件仍占有唯一键，重投不会让通知复活。

## 服务间写入

业务服务使用各自数据库中的 `t_notification_outbox`：发布评论、评论点赞、笔记点赞/收藏及关注关系变更时，在业务事务内写入 outbox；共享发布器收到 RocketMQ 成功响应后删除记录，失败时保留并定时重试。部署前分别在评论、笔记、关注关系数据库执行 [`评论 outbox`](../comment/comment-biz/src/main/resources/db/notification-outbox.sql)、[`笔记 outbox`](../note/note-biz/src/main/resources/db/notification-outbox.sql)、[`关注 outbox`](../user-relation/user-relation-biz/src/main/resources/db/notification-outbox.sql)。评论数据库还需执行 [`评论作者字段迁移`](../comment/comment-biz/src/main/resources/db/notification-comment-author.sql)，并确保评论服务能通过 NoteClient 调用笔记作者查询接口。

通知服务以独立消费组订阅 `NotificationEventTopic`，在数据库事务中按 `(source, source_event_id, recipient_id)` 唯一键幂等写入；listener 返回成功发生在事务提交之后，异常交由 RocketMQ 重试。业务事件不通过同步 HTTP 写通知。
