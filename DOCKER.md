# Docker 中间件使用说明

## 一键启动本地开发依赖

在仓库根目录双击 `启动开发环境.cmd`，或在 PowerShell 中运行 `./启动开发环境.ps1`。脚本通过根目录的 `compose.yml` 启动 Elasticsearch 9、Kibana、Head、MySQL、Redis、MinIO、Nacos 和 RocketMQ，所有服务会在 Docker Desktop 归入 `xiaohongshu` 项目。需要先启动 Docker Desktop。

旧版 Python 用户服务和 PostgreSQL 使用 `legacy` profile，不会随一键启动运行。需要恢复旧服务时可运行 `docker compose --profile legacy up -d`；PostgreSQL 继续使用原数据卷。

MySQL 地址为 `127.0.0.1:13306`，Redis 地址为 `127.0.0.1:6379`。MinIO、Nacos 和 RocketMQ 的管理/连接地址见下方各服务说明。

## Elasticsearch 9.1.4 与 IK 中文分词

本地 Elasticsearch 使用单节点 Docker 服务，镜像在构建时安装与 Elasticsearch 同版本的 IK 插件。服务只绑定本机，关闭的安全认证仅适用于本地开发。

| 项目 | 当前配置 |
| --- | --- |
| 容器 | `xiaohongshu-elasticsearch` |
| Elasticsearch / IK | `9.1.4` |
| 地址 | `http://127.0.0.1:9200` |
| 数据卷 | `xiaohongshu_elasticsearch-data` |

在仓库根目录构建并启动：

```powershell
docker compose up -d --build elasticsearch
curl.exe -fsS http://127.0.0.1:9200/_cat/plugins?v
```

用 `_analyze` 验证中文分词：

```powershell
curl.exe -fsS -X POST http://127.0.0.1:9200/_analyze `
  -H "Content-Type: application/json" `
  -d '{"analyzer":"ik_max_word","text":"中华人民共和国国歌"}'
```

升级 Elasticsearch 时，同时更新 `docker/elasticsearch/Dockerfile` 与根目录 `compose.yml` 的版本，并确保 IK 发布端提供对应版本；插件与集群版本不匹配时节点无法启动。

## Kibana 和 Elasticsearch Head

Kibana 使用与 ES 9 匹配的 `9.1.4` 镜像，并连接本地 Elasticsearch。Head 使用 `mobz/elasticsearch-head:5-alpine`。服务仅绑定本机：Elasticsearch API 在 [http://127.0.0.1:9200](http://127.0.0.1:9200)，Kibana 在 [http://127.0.0.1:5601](http://127.0.0.1:5601)，Head 在 [http://127.0.0.1:9100](http://127.0.0.1:9100)。在 Head 中连接 `http://127.0.0.1:9200`。

## MinIO 对象存储

本地 MinIO 使用根目录的 [compose.yml](compose.yml) 部署，两个端口均绑定 `127.0.0.1`。

| 项目 | 当前配置 |
| --- | --- |
| 容器 | `xiaohongshu-minio` |
| 镜像 | `minio/minio:RELEASE.2023-09-30T07-02-29Z` |
| S3 API | [http://127.0.0.1:19000](http://127.0.0.1:19000) |
| Web 控制台 | [http://127.0.0.1:19001](http://127.0.0.1:19001) |
| 登录凭据 | `docker/credentials/minio.env` 中的 `MINIO_ROOT_USER` 和 `MINIO_ROOT_PASSWORD` |
| 数据卷 | `minio_minio-data`，挂载至容器内的 `/data` |
| 重启策略 | `unless-stopped` |

在项目根目录执行以下命令启动并检查服务。健康检查预期返回 HTTP 200。

```powershell
docker compose up -d
docker compose ps
curl.exe -fsS -o NUL -w "HTTP %{http_code}\n" http://127.0.0.1:19000/minio/health/live
docker compose logs --tail 50 minio
```

停止服务使用 `docker compose stop`，数据保留在原命名卷中。

### 启动项目的对象存储服务

在项目根目录运行以下命令启动对象存储服务，服务默认监听 `127.0.0.1:8083`，启动时创建 `xiaohongshu` 存储桶。

```powershell
Get-Content docker/credentials/minio.env | ForEach-Object {
    $name, $value = $_ -split '=', 2
    [Environment]::SetEnvironmentVariable($name, $value, 'Process')
}
cd backend
mvn -pl oss/oss-biz -am package -DskipTests
java -jar oss/oss-biz/target/oss-biz-0.0.1-SNAPSHOT.jar
```

内部接口 `POST /objects` 接受 multipart 字段 `file` 并返回对象 key，`GET /objects/{key}` 以附件形式下载。文件上限为 20 MB。可通过 `MINIO_ENDPOINT`、`MINIO_BUCKET`、`STORAGE_PORT` 和 `STORAGE_BIND_ADDRESS` 配置服务。保持对象存储服务仅对网关及可信内网开放。

`STORAGE_PROVIDER` 默认是 `minio`。要接入新的存储后端，实现 `FileStorageStrategy` 并注册为 Spring Bean，再将 `STORAGE_PROVIDER` 设为该策略的 `provider()` 返回值。服务启动时检查提供方标识，并按配置创建 MinIO 或阿里云 OSS 客户端。

上传入口通过 `FileProcessingStrategyFactory` 选择普通文件、图片或视频策略。新增处理类型时，实现 `FileProcessingStrategy` 并注册为 Spring Bean，调用入口按 `type()` 的返回值选用。策略负责大小校验和内容类型识别，存储后端由 `STORAGE_PROVIDER` 配置。

对象存储服务监听 Nacos 的 `object-storage.properties`。发布 `minio.endpoint` 或 `minio.bucket` 后，新请求会使用更新后的客户端和存储桶。切换存储位置前先迁移原对象并保留对象 key，再切换配置。`storage.provider` 在启动时选择策略，切换提供方需要重启。MinIO 凭据由部署环境注入。

用户服务可注入 `FileFeignApi`，按 Nacos 服务名 `object-storage` 调用 `POST /file/test`。两个服务启动并注册到同一命名空间和分组后，可用有效的登录令牌直连用户服务验证该调用。

```powershell
curl.exe -fsS -X POST http://127.0.0.1:8084/user/file/test -H "Authorization: Bearer $env:XHS_LOGIN_TOKEN"
```

本地直连对象存储时，可在用户服务进程中设置 `USER_STORAGE_URL=http://127.0.0.1:8083`。

### 密码登录与用户服务

认证服务通过 Feign 调用用户服务的内部接口 `POST /internal/users/by-phone`，请求体为 `{"phone":"13800000000"}`。接口返回有效账号的用户主键和 BCrypt 哈希，查询不到时返回空数据。接口仅供服务间使用，部署时使用私有网络或 HTTPS，并在认证服务和用户服务进程中注入同一随机密钥 `USER_LOGIN_LOOKUP_TOKEN`。用户服务通过 `X-User-Lookup-Token` 请求头校验该密钥。

认证服务默认通过 Nacos 按服务名 `user` 寻址。本机直连时可在认证服务进程中设置 `AUTH_USER_URL=http://127.0.0.1:8084`。

## 阿里云 OSS

预先创建私有 Bucket，为对象存储服务的 RAM 身份在该 Bucket 的对象范围内授予 `oss:PutObject`、`oss:GetObject` 和 `oss:DeleteObject`。删除权限用于清理上传失败时可能已经写入的视频和封面。对象上传通过 OSS Java SDK 使用 V4 签名。[阿里云 OSS Java SDK 文档](https://www.alibabacloud.com/help/en/oss/developer-reference/oss-java-sdk/)

在启动 `oss-biz` 的进程中设置以下环境变量，再按上节的 Maven 和 Java 命令启动服务。AccessKey 从部署平台的密钥配置注入。

| 环境变量 | 用途 |
| --- | --- |
| `STORAGE_PROVIDER` | 设为 `aliyun` |
| `OSS_ENDPOINT` | Bucket 所在地域的 OSS Endpoint，例如 `https://oss-cn-hangzhou.aliyuncs.com` |
| `OSS_REGION` | Bucket 地域 ID，例如 `cn-hangzhou` |
| `OSS_BUCKET` | 已创建的 Bucket 名称 |
| `OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET` | RAM AccessKey |

网关默认通过 Nacos 发现 `object-storage`。本机直连时可在网关进程中设置 `STORAGE_SERVER=http://127.0.0.1:8083`。如果网关路由由 Nacos 接管，同步本地 `application.yml` 中的 `media-upload` 和 `media-read` 路由。

| 网关接口 | 用途 |
| --- | --- |
| `POST /api/upload/single` | 登录后上传图片或头像。multipart 字段 `file`，上限 10 MB |
| `POST /api/upload/video` | 登录后上传视频。multipart 字段 `file`，上限 100 MB。可携带 `thumbnail` 封面，封面上限 10 MB |
| `GET /api/media/{id}` | 根据上传响应中的 `data.url` 或 `data.coverUrl` 读取媒体。支持 HEAD 和字节范围请求 |

媒体地址可保存到帖子或头像记录。持有地址的访客可以读取对应媒体，网关经对象存储服务从私有 Bucket 取回内容。生产前端使用同域 `/api` 转发；如果前面还有反向代理，将请求体上限设为至少 111 MB。后端切换时保留完整对象 key 和 `Content-Type`，媒体对象存放在 `media/` 前缀下。

## Redis 7.2

认证服务本地 Redis 容器为 `xiaohongshu-redis`，地址为 `127.0.0.1:6379`，数据库为 0，开发密码为 `qwe123!@#`。数据存储在 Docker 卷 `xiaohongshu-redis-data`，已启用 AOF 和 `unless-stopped` 重启策略。该密码仅供本地开发使用。

```powershell
docker ps -a --filter name=xiaohongshu-redis
docker logs --tail 50 xiaohongshu-redis
docker start xiaohongshu-redis
docker stop xiaohongshu-redis
docker exec -it xiaohongshu-redis redis-cli --askpass
```

新环境可使用以下命令创建容器；若 6379 端口已被占用，应先处理端口冲突或调整端口映射和 `REDIS_PORT`。

```powershell
docker run -d --name xiaohongshu-redis --restart unless-stopped `
  -p 127.0.0.1:6379:6379 -v xiaohongshu-redis-data:/data `
  redis:7.2.3 redis-server --appendonly yes --requirepass 'qwe123!@#'
```

认证服务可通过 `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` 和 `REDIS_DATABASE` 覆盖连接配置。真实 Redis 读写测试默认执行，运行测试前请启动 Redis；也可在 `backend` 目录单独运行：

```powershell
mvn -pl auth -am test '-Dtest=RedisTests' '-Dsurefire.failIfNoSpecifiedTests=false'
```

## MySQL 8.0

本地开发使用的容器信息：

| 项目 | 配置 |
| --- | --- |
| 容器名 | `xiaohongshu-mysql8` |
| 镜像 | `mysql:8.0` |
| 本机地址 | `127.0.0.1` |
| 宿主机端口 → 容器端口 | `13306 → 3306` |
| 用户名 | `root` |
| 本地开发密码 | `74W2UAMkih5rDCKcmwNA4g9s` |
| 数据库 | `xiaohongshu_auth` |
| 数据卷 | `xiaohongshu-mysql8-data` |

以上密码仅用于当前本地开发容器。该文档包含凭据，分享或提交前应移除密码；远程环境请使用单独的账号和密码。端口仅绑定本机，不能从其他机器直接访问。容器配置了 `unless-stopped` 重启策略。

### 查看与管理

```powershell
docker ps -a --filter name=xiaohongshu-mysql8
docker logs --tail 50 xiaohongshu-mysql8
docker start xiaohongshu-mysql8
docker stop xiaohongshu-mysql8
docker restart xiaohongshu-mysql8
```

进入 MySQL 客户端后输入密码：

```powershell
docker exec -it xiaohongshu-mysql8 mysql -uroot -p
```

在客户端中可执行 `SHOW DATABASES;` 查看数据库。容器删除不会自动删除命名数据卷；不要删除该数据卷，除非确定不再需要其中的数据。

### 创建新容器

已有同名容器时无需重复创建。以下命令用于新环境，将密码替换为自己的密码：

```powershell
docker run -d --name xiaohongshu-mysql8 `
  --restart unless-stopped `
  -p 127.0.0.1:13306:3306 `
  -e MYSQL_ROOT_PASSWORD='替换为你的密码' `
  -e MYSQL_DATABASE=xiaohongshu_auth `
  -v xiaohongshu-mysql8-data:/var/lib/mysql `
  mysql:8.0
```

`MYSQL_ROOT_PASSWORD` 和 `MYSQL_DATABASE` 仅在数据目录首次初始化时生效；复用已有数据卷不会重置密码或重新创建数据库。

### 认证服务连接

在启动认证服务的 PowerShell 中设置：

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:13306/xiaohongshu_auth?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME = 'root'
$env:DB_PASSWORD = '74W2UAMkih5rDCKcmwNA4g9s'
```

然后从 `backend` 目录启动认证服务。默认使用 `local` 环境，本地数据源配置见 `backend/auth/src/main/resources/application-local.yml`；公共配置见 `application.yml`。


### 切换到远程 MySQL

无需修改代码，在启动认证服务的环境中覆盖以下三个变量：

```powershell
$env:SPRING_PROFILES_ACTIVE = 'prod'
$env:DB_URL = 'jdbc:mysql://远程主机:远程端口/xiaohongshu_auth?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:DB_USERNAME = '远程数据库用户名'
$env:DB_PASSWORD = '远程数据库密码'
```

远程主机和端口以实际部署信息为准。若 MySQL 部署在远程 Docker 中，从远程宿主机以外访问时需要使用服务器可达地址和发布的宿主机端口，并配置网络访问和数据库账号权限。当前本地容器只绑定 `127.0.0.1`，无法直接远程访问。

如果认证服务也运行在与 MySQL 相同的 Docker 网络内，应使用容器名或 Compose 服务名与容器端口 `3306`，而不是 `localhost:13306`。环境变量只对当前 PowerShell 会话及其启动的进程生效；远程凭据请在部署环境中配置，不要写入此文档。

`prod` 环境的数据源必须通过 `DB_URL`、`DB_USERNAME` 和 `DB_PASSWORD` 提供；测试使用独立的 H2 内存数据库。`SPRING_PROFILES_ACTIVE` 未设置时默认使用 `local`。

## 邮件告警

公共模块提供 `AlarmInterface` 和 `MailAlarmHelper`。业务服务可配置 `spring.mail.host`、`spring.mail.port`、`spring.mail.username`、`spring.mail.password` 等邮件服务器参数，并按需注册：

```java
@Bean
AlarmInterface mailAlarmHelper(JavaMailSender sender,
        @Value("${alarm.mail.from}") String from,
        @Value("${alarm.mail.to}") String to,
        @Value("${alarm.mail.subject:系统告警}") String subject) {
    return new MailAlarmHelper(sender, from, to, subject);
}
```

`send` 接受非空的纯文本内容，发送失败或内容为空时返回 `false`；返回 `true` 表示邮件服务器接受了发送请求，不代表收件人已收到。凭据应通过部署环境注入。若需要 Nacos 修改配置后重建该 Bean，可在上述 Bean 方法上添加 `@RefreshScope`，并确保业务服务启用了配置刷新。

## Nacos 服务注册与配置中心

认证、网关、用户、评论及对象存储服务默认注册到 `127.0.0.1:8848` 的 `DEFAULT_GROUP`，并监听各自的 Data ID。使用 Nacos 3.x，服务端的 8848 和 9848 端口需要对客户端可达。

| 服务名 | Data ID | 导入覆盖变量 |
| --- | --- | --- |
| `auth` | `xiaohashu-auth`（YAML） | `NACOS_CONFIG_IMPORT` |
| `gateway` | `gateway.properties` | `GATEWAY_NACOS_CONFIG_IMPORT` |
| `user` | `user.properties` | `USER_NACOS_CONFIG_IMPORT` |
| `comment` | `comment.properties` | `COMMENT_NACOS_CONFIG_IMPORT` |
| `object-storage` | `object-storage.properties` | `STORAGE_NACOS_CONFIG_IMPORT` |

连接参数可通过 `NACOS_SERVER_ADDR`、`NACOS_NAMESPACE`（命名空间 ID）、`NACOS_GROUP`、`NACOS_USERNAME` 和 `NACOS_PASSWORD` 设置。认证配置中心还支持 `NACOS_ACCESS_KEY` 和 `NACOS_SECRET_KEY`。凭据通过部署环境注入。跨主机或容器部署时，`NACOS_DISCOVERY_IP` 应设置为网关可达的实例地址，服务监听地址也应保证该地址可达。本机默认注册 `127.0.0.1`。

无 Nacos 的本机启动可设置 `NACOS_DISCOVERY_ENABLED=false`，并在网关进程中设置 `AUTH_SERVER`、`USER_SERVER`、`STORAGE_SERVER` 为相应 HTTP 地址。动态导入默认允许使用本地配置启动，开启服务注册时仍需能连接 Nacos。

在对应命名空间和分组中新建 Data ID `xiaohashu-auth`，配置格式选择 YAML，例如：

```yaml
auth:
  rate-limit:
    send:
      ip-max: 37
```

此示例将验证码发送的单 IP 请求上限设为每小时 37 次。登录后访问 `GET /test` 可查看当前阈值；经网关访问为 `/api/test`，需要有效的 `satoken`。按实际流量，可分别配置 `auth.rate-limit.send`、`auth.rate-limit.code`、`auth.rate-limit.password` 下的 `phone-max`、`ip-max`、`phone-seconds`、`ip-seconds`，均为正整数。默认依次为：发送 1/30 次、10/3600 秒；验证码和密码验证均为 5/30 次、900/900 秒（每组分别对应手机号/IP）。验证码默认有效 3 分钟，重发会替换旧码并重新计算有效期。成功请求也计入额度；计数采用首次请求起的固定窗口。修改阈值后沿用已有计数和窗口；修改窗口时已有键的过期时间不变，新的窗口长度从键过期后生效。

发布更新后，认证服务中的限流组件及测试接口会刷新。更换前缀会使用新的 Redis 键，原有限流计数不再沿用，因此不要把频繁更换前缀作为常规调参方式。数据库连接池、Redis 连接、Sa-Token 等其他组件的配置并不因此保证运行时生效。

默认导入为 `optional:nacos:xiaohashu-auth?refreshEnabled=true&preference=remote`，Nacos 或配置缺失时允许使用本地配置启动；生产环境若必须依赖远程配置，可设置 `NACOS_CONFIG_IMPORT=nacos:xiaohashu-auth?refreshEnabled=true&preference=remote`，使首次加载失败时启动失败。远程配置优先于本地配置；可用该变量覆盖 Data ID 和导入参数，无扩展名的 Data ID 默认按 YAML 解析；同时请为不同环境使用独立命名空间或分组。测试配置禁用 Nacos，避免依赖外部配置中心。

## API 网关与鉴权

网关模块 `backend/gateway` 默认监听 `8081`，转发时移除 `/api` 前缀。认证和其他通用请求默认使用 `lb://auth`，用户资料路由使用 `lb://user`，媒体路由使用 `lb://object-storage`。可通过 `AUTH_SERVER`、`USER_SERVER` 和 `STORAGE_SERVER` 覆盖上游地址。跨容器部署时可设置 `AUTH_BIND_ADDRESS=0.0.0.0`，并通过私有网络和防火墙限制认证服务只接受网关访问。

从 `backend` 目录构建并分别启动认证服务和网关：

```powershell
mvn -pl auth,gateway -am package -DskipTests
java -jar auth/target/auth-0.0.1-SNAPSHOT.jar
# 在另一个终端运行
java -jar gateway/target/gateway-0.0.1-SNAPSHOT.jar
```

前端 Vite 开发代理默认指向 `http://localhost:8081`，可通过 `GATEWAY_SERVER` 覆盖；生产环境需要将同源 `/api/` 反向代理到网关。认证服务和网关必须连接同一 Redis 实例和数据库，并保持 Sa-Token 的 token 名、会话相关配置一致；`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`、`REDIS_DATABASE` 在两个进程分别设置，默认值仅适合本机开发。

网关对 `/api/**` 校验登录。公开接口的 HTTP 方法和路径由 `PublicAuthRoutes` 定义。受保护接口使用 `Authorization: Bearer <token>`，令牌来自认证服务登录响应的 `data`。省略 `Authorization` 时仍兼容旧 `satoken` 请求头或 Cookie。

网关自身的错误响应包含 `success`、`errorCode`、`message` 和 `data`。缺少凭证、格式错误和会话失效均返回 HTTP 401，提示随原因变化。鉴权依赖不可用返回 503，连接上游失败返回 502。下游已返回的状态码和响应体直接转发。

网关丢弃客户端传入的 `userId` 请求头。受保护请求通过鉴权后，网关将 Sa-Token 会话中的用户 ID 写入转发请求的 `userId` 请求头。公开接口的转发请求省略该请求头。下游仅在确认请求来自网关时使用该请求头，并继续校验角色和资源权限。请求头键名由公共模块的 `GlobalConstants.USER_ID_HEADER` 定义。

网关可从 `gateway.properties` 加载路由配置。配置订阅会刷新 Spring 环境，具体组件是否重新加载取决于该组件的刷新机制。数据库连接设置在重启时应用。

注意：认证服务默认不信任客户端转发的 IP 请求头，经过网关后其 IP 限流会把网关地址当作客户端地址，多位用户可能共享同一 IP 限额。部署时须按实际代理拓扑配置可信代理链，限制认证服务只能从可信网关访问，并确保边界代理清除或安全重建外部转发头；不要直接信任客户端提供的 `X-Forwarded-For`。部署后从两个不同来源及伪造转发头分别请求，核对 Redis 限流键是否对应真实来源，再按共享网络规模和流量调整 IP 阈值。当前仓库没有确定的生产代理拓扑，默认不会自动启用转发头解析。

## RocketMQ 5.5.0

本地开发通过根目录的 `compose.yml` 启动 RocketMQ NameServer 和单节点 Broker，数据和日志保存在 Docker 命名卷。服务仅绑定本机：NameServer `127.0.0.1:9876`，Broker `127.0.0.1:10911`（另有快速通道 10909）。Broker 对外通告 127.0.0.1，此配置适用于运行在宿主机上的客户端，不适合其他容器或远程主机；远程部署须调整通告地址、端口、安全及认证配置。首次启动由初始化容器设置数据卷权限。

```powershell
docker compose up -d namesrv broker
docker compose ps namesrv broker
docker logs --tail 50 xiaohongshu-rocketmq-broker
docker compose stop namesrv broker
```

认证服务依赖 Apache RocketMQ 的 remoting Java 客户端。默认不启用生产者；启动认证服务前设置以下环境变量启用：

```powershell
$env:ROCKETMQ_ENABLED = 'true'
$env:ROCKETMQ_NAME_SERVER = '127.0.0.1:9876'
$env:ROCKETMQ_PRODUCER_GROUP = 'xiaohongshu-auth-producer'
```

启用后可在 Spring 组件中注入 `DefaultMQProducer`，使用客户端 API 发送消息。`producer.start()` 不保证服务端可用，发送结果及异常需要业务处理。当前没有指定业务消息场景，因此尚未将消息发送绑定到注册或登录流程，也没有业务消费者。Broker 禁用自动建 Topic；使用前需创建 Topic，例如：

```powershell
docker exec xiaohongshu-rocketmq-broker sh mqadmin updateTopic -n namesrv:9876 -b 127.0.0.1:10911 -t xiaohongshu_integration_test
```

在 `backend` 目录运行真实收发测试（需先启动容器并创建上面的测试 Topic）：

```powershell
mvn -pl auth -am test '-Dtest=RocketMqIntegrationTest' '-Dsurefire.failIfNoSpecifiedTests=false' '-Drocketmq.integration=true'
```

以上为本机开发配置，生产环境还需按业务配置 Topic、消费者组、可靠投递及访问控制。

## 认证与权限规则

密码接口均为 JSON POST：`/user/password/set`（已登录，提交 `code`、`password`，验证码发往账号绑定手机号，仅允许首次设置）、`/user/password/change`（已登录，提交 `oldPassword`、`password`）、`/user/password/reset`（无需登录，提交 `phone`、`code`、`password`）。验证码通过现有发送接口获取，只能使用一次；找回不会自动创建账号。新密码长度为 8–72 个字符且 UTF-8 不超过 72 字节。密码事务提交后，所有旧版本会话（包括当前会话）均失效，须重新登录。网关地址须加 `/api` 前缀。

上线前先在认证 MySQL 主库执行一次 `backend/auth/src/main/resources/db/session_version.sql`，再一起更新认证服务和网关。两者都通过 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 连接同一主库，网关只需读取 `t_user` 的 `id` 和 `session_version`。升级前签发且没有版本的会话需要重新登录。

密码哈希和会话版本在同一个 MySQL 事务中更新，回滚时原密码和会话继续有效。认证服务与网关逐次从主库校验版本，版本不符返回 401，版本查询失败返回 503。Redis 中的旧会话按原 TTL 自然过期，密码更新不批量注销 Redis 会话。

网关和认证服务使用同一份公开路径清单，按 HTTP 方法和路径精确匹配。公开接口包括 `GET /`、`GET /user/doLogin`、`POST /user/doLogin`、`POST /user/login`、`POST /user/register`、`POST /user/password/reset`、`POST /verification/code/send` 和 `GET /user/isLogin`。通过网关访问时路径加上 `/api` 前缀，例如 `POST /api/user/login`。退出登录 `POST /user/logout` 需要有效会话。

`user` 为普通用户，初始化权限包括 `note:publish`、`comment:publish`；笔记及评论发布接口尚未实现，权限码本身不会创建功能。`admin` 为管理员，初始化拥有上述权限和 `admin:diagnostics`，后者限制认证服务现有的 `GET /test2`、`POST /test2` 诊断接口；`GET /test` 只要求登录。没有自动赋予管理员角色的注册流程，也没有管理员账号管理接口。角色及权限由数据库查询，权限撤销后下一次权限检查即生效。Token 身份校验不会自动查询账号是否被禁用；禁用账号时应同时使其现有会话失效。

数据库初始化脚本见 `backend/auth/src/main/resources/db/permissions.sql`，可重复执行，但它会补回脚本定义的角色权限，若有意撤销过这些权限请勿直接重跑。脚本只创建角色及权限，不会指定管理员账号；请先确认具体用户，再由受信任的数据库管理员分配 `admin` 角色。认证服务即使经网关保护，也应限制直接网络访问；网关只检查登录，细粒度权限由业务服务执行。

### 当前版本的刷新兼容修复

Spring Cloud Alibaba 2025.0.0.0 在 `spring.config.import` 加载配置时存在刷新属性源不匹配的问题。各服务共用 `backend/framework/nacos-config-compat` 中的 `NacosConfigDataLoader`，并在应用类路径中优先加载该类。升级到包含上游修复的兼容正式版本后，应移除兼容模块并重新验证配置刷新。[上游修复 PR #4346](https://github.com/alibaba/spring-cloud-alibaba/pull/4346)

本机 Nacos 3 通过根目录的 `compose.yml` 启动，控制台 http://127.0.0.1:18080，客户端地址 127.0.0.1:8848。Docker 命名卷保存数据和日志，Docker 重启后容器自动启动。该配置仅监听本机且关闭客户端鉴权，只适用于本地开发，不用于生产或对外开放。停止服务使用 `docker compose stop nacos`，不要加 `-v` 以免删除数据卷。

认证服务的 `alarm.type` 默认为 `mail`，可通过环境变量 `ALARM_TYPE` 或上述 Nacos Data ID 中的 `alarm.type` 设置为 `mail` 或 `sms`；配置刷新后会重新选择实现。当前认证服务的两个实现仅记录日志并返回 true，尚未实际发送邮件或短信。此显式导入的 Data ID 不会自动拼接 profile，如需 `xiaohashu-auth-dev.yaml`，请通过 `NACOS_CONFIG_IMPORT` 显式指定。

