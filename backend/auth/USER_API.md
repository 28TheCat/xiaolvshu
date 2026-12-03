# 注册和登录接口

接口均使用 JSON；响应使用统一的 `success`、`message`、`errorCode`、`data` 格式。

## 登录令牌

认证服务使用 Sa-Token 随机令牌，Redis key 形如 `satoken:login:token:<UUID>`，便于在 Redis 客户端按冒号分层查看。登录接口在 `data` 中返回令牌。后续请求使用 `Authorization: Bearer <token>`。省略 `Authorization` 时仍接受 `satoken` 请求头或 Cookie。URL 和表单参数中的令牌会被忽略。

Redis 保存并检查登录状态，令牌有效期、退出登录和令牌撤销沿用 Sa-Token 设置。切换令牌格式后，既有 JWT 登录态不再兼容，用户需要重新登录；按需清理旧 Redis 登录键。

1. `POST /verification/code/send`，请求 `{"phone":"13800000000"}`。验证码有效期为 3 分钟；同一手机号每 10 秒最多发送 1 次，重发会使旧码失效并重新计算有效期。接口响应在所有环境均包含 `data.code`，供前端弹窗展示；已接入短信服务时也会尝试发送短信。
2. `POST /user/register`，请求 `{"phone":"13800000000","password":"password123","code":"123456"}`。手机号须以 1 开头且为 11 位，密码为 8–72 个字符且 UTF-8 编码不超过 72 字节，验证码为 6 位数字。成功返回 200；验证码错误或失效返回 400（`AUTH-20001`），手机号已注册返回 409（`AUTH-20006`）。验证码成功验证后即被消费，连续输错 5 次后失效；注册失败需重新获取验证码。

数据库访问或事务发生故障时，注册返回 503，错误码 `AUTH-20008`。由于提交结果可能无法确定，请先使用注册时的密码尝试登录；若确认尚未注册，重新获取验证码后再注册。原验证码已消费，不能用于重试；获取新验证码仍受发送频率限制。
3. `POST /user/doLogin`，请求 `{"phone":"13800000000","password":"password123"}`。成功时 `data` 为登录令牌。凭据错误或账号不可用返回 401。带上 `Authorization: Bearer <token>` 调用 `GET /user/isLogin` 可检查登录状态。

注册依赖 MySQL `t_user` 表的自增 `id`、唯一 `phone` 和 `xiaohongshu_id`，以及 `nickname`、`password`、`status`、`is_deleted` 字段；`status` 和 `is_deleted` 默认均为 0。注册不自动登录。

## 统一登录接口

`POST /user/login` 接受 `phone` 和 `type`：`type: 1` 时传入六位 `code`；`type: 2` 时传入 `password`。成功时 `data` 为令牌。验证码错误或失效返回 401（`AUTH-20001`）。验证码验证成功后，未注册的手机号会自动创建账号并分配普通用户角色；该账号初始没有密码。停用或已删除的账号不能登录或重新注册。验证码与注册共用，一次有效，连续输错 5 次后失效。数据库或事务故障返回 503，验证码已消费，需重新获取后尝试登录。原 `/user/doLogin` 密码登录入口继续保留。

| 场景 | HTTP 状态 | 业务错误码 |
| --- | --- | --- |
| `/user/login` 缺少 `type` 或传入不支持的类型值 | 400 | `AUTH-20002` 登录类型错误 |
| 密码登录时未找到可登录的账号 | 401 | `AUTH-20003` 该用户不存在 |
| 密码不匹配或账号尚未设置密码 | 401 | `AUTH-20004` 手机号或密码错误 |

两个密码登录入口使用相同的账号查询和密码校验。

权限初始化脚本位于 `src/main/resources/db/permissions.sql`，包含普通用户角色和发布笔记、发布评论权限。新用户注册时在同一数据库事务内分配普通用户角色。已有正常用户可通过一次性脚本 `src/main/resources/db/backfill_user_roles.sql` 补充分配；不要在应用启动时反复执行，以免恢复已撤销的角色。Sa-Token 根据数据库实时查询角色和权限；未登录返回 401，无权限返回 403。发布笔记及评论的业务接口尚未实现；新增接口时分别使用 `@SaCheckPermission("note:publish")`、`@SaCheckPermission("comment:publish")`。

注册事务提交后，尽力将普通用户角色标识 `user` 写入 Redis `user:roles:{用户数据库ID}`，有效期 5 分钟；缓存失败不影响已提交的注册。当前鉴权仍实时查询数据库，角色缓存尚未用于鉴权。注册时按 `role_key` 查询启用且未删除的普通用户角色实际 ID，不依赖固定数值。

## 递增小红书 ID 的分配和恢复

两个注册入口共用生成器，`xiaohongshu_id` 存数字字符串，昵称默认为 `小红薯` 加号码。数据库保留 `xiaohongshu_id` 唯一约束。每次分配时，服务读取 `t_user` 中最大的 15 位纯数字小红书号，再由 Redis Lua 原子地取数据库最大号、Redis 当前值和 `9999` 中的较大值并递增。Redis 计数键为 `xiaohashu.id.generator`，不设置过期时间，也不要将它纳入会淘汰数据的缓存策略。

不需要 `t_id_generator` 表或手动初始化水位。Redis 键缺失或回退时，生成器会根据 `t_user` 中已分配的号码恢复下限；Redis 中已有更高计数时则继续递增，避免复用已分配号码。若数据库和 Redis 同时从旧备份恢复，或 Redis 计数器被人工改高，需先停止注册写入并核对发号历史，再恢复服务。

## 获取当前登录用户

携带 `Authorization: Bearer <token>` 调用 `GET /user/me`，经网关调用 `GET /api/user/me`。成功时 `data` 包含当前用户的 `user_id`（小红书号，字符串）、`nickname` 和 `avatar`（可为空）。会话无效时返回 401。原 `GET /user/isLogin` 返回布尔值，适用于只需检查会话状态的客户端。

## 修改当前用户资料

用户服务提供 `POST /user/update`，经网关调用 `POST /api/user/update`。请求须携带 `Authorization: Bearer <token>`，使用 `multipart/form-data`，至少提交一个字段。更新对象始终由登录会话确定。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `avatar` | 文件 | 头像图片，单张最大 10 MB |
| `nickname` | 字符串 | 昵称，去除首尾空白后须为 1–24 个字符 |
| `sex` | 整数 | 取值为 0、1 或 2 |
| `birthday` | 日期 | 格式为 `yyyy-MM-dd`，须为今天或过去的日期 |
| `introduction` | 字符串 | 个人介绍，最多 100 个字符，空字符串可清空 |
| `backgroundImg` | 文件 | 主页背景图，单张最大 10 MB |

省略字段时保留其当前值。成功返回 HTTP 200 和 `success: true`。参数错误返回 400，会话无效返回 401，文件超限返回 413，图片格式不支持返回 415，图片存储服务异常返回 502。用户服务用 `USER_STORAGE_URL` 连接对象存储服务，默认是 `http://127.0.0.1:8083`。

## 退出登录

`POST /user/logout` 通过 `Authorization: Bearer <token>` 携带当前令牌，无需请求体。通过网关调用 `POST /api/user/logout`。

- HTTP 200 时，响应中的 `success` 和 `data` 均为 `true`。当前令牌立即失效，同一账号的其他独立令牌仍可使用。
- 缺少有效令牌时返回 HTTP 401，错误码为 `COMMON_401`。使用同一令牌重复退出也返回 401。收到 200 或 401 后，客户端可以清除本地令牌。

## 修改密码

登录后调用 `POST /user/password/update`，经网关调用 `POST /api/user/password/update`。请求携带 `Authorization: Bearer <token>`，JSON 请求体如下。

```json
{"oldPassword":"old-password","newPassword":"new-password"}
```

新密码须为 8–72 个字符，UTF-8 编码最多 72 字节。服务校验旧密码后，用 BCrypt 生成带随机盐的新哈希并更新会话版本。成功返回 HTTP 200，已有会话失效，客户端需重新登录。会话无效或旧密码错误返回 401，密码格式不符合要求返回 400，并发状态冲突返回 409，超限返回 429。旧客户端可继续使用 `password` 字段及 `POST /user/password/change` 路径。

## 防刷限制

发送验证码：每个手机号 10 秒 1 次、每个来源 IP 1 小时 30 次。密码登录及验证码校验分别限制每个手机号 15 分钟 5 次、每个来源 IP 15 分钟 30 次；注册和验证码登录共享验证码校验额度，两种密码登录入口共享额度。为防止并发绕过，成功和失败请求均计入额度，窗口从首次请求开始。超限返回 HTTP 429（`AUTH-20007`），等待窗口结束后重试。发送额度独立于验证码，消费、输错删除或短信发送失败不会重置额度。Redis 不可用时请求失败，不会跳过限制。

IP 使用服务器看到的连接来源地址，不直接信任客户端提供的转发头。部署在反向代理后时，应由可信代理及服务器安全地配置真实客户端地址；否则所有用户可能共享代理 IP 的额度。

## 请求中的用户上下文

认证服务在受保护接口通过 Sa-Token 和会话版本校验后，将数据库用户 ID 放入 `UserContext`。已登录业务使用 `UserContext.requireUserId()`，允许匿名访问的业务使用 `UserContext.getUserId()`，匿名时返回 `null`。过滤器在请求开始和结束时清理上下文。

Spring 默认的 `@Async` 执行器会复制提交任务时的 `UserContext`，任务结束后恢复工作线程的原有上下文。使用 `CompletableFuture` 时，可显式传入 Spring 的 `applicationTaskExecutor`。自建线程池可通过 `TtlExecutors` 包装后提交任务。跨服务调用仍通过 HTTP 传递身份，并按下游服务的约定校验。
