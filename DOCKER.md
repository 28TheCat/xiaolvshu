# Docker 中间件使用说明

## 一键启动本地开发环境

先启动 Docker Desktop，准备 JDK 17（设置 `JAVA_HOME`）、Maven、Node.js、npm、Python 3.9+ 和 PyYAML（`py -3 -m pip install PyYAML`）。在仓库根目录双击 `启动开发环境.cmd`，或在 PowerShell 执行 `./启动开发环境.ps1`。成功后打开 [前端首页](http://127.0.0.1:5173/)，网关为 `http://127.0.0.1:8081`。

脚本读取 `config/credentials.local.yml` 并启动 Compose。缺少 Vite 时执行 `npm ci`。每次启动都执行 Maven 全量 `clean package`（跳过测试），核对网关 JAR 中的 gRPC 版本后启动 13 个 Java 服务和 Vite。认证使用 local，其他服务使用 dev。笔记使用 8087，计数使用 8091。已在 5173 运行且首页匹配的前端会被复用。

| PowerShell 命令 | 用途 |
| --- | --- |
| `./启动开发环境.ps1 -Check` | 立即检查中间件端口、后端和前端，失败时列出服务名和端口并返回非零退出码 |
| `./启动开发环境.ps1 -Stop` | 停止本脚本启动的 Java 服务和 Vite，保留 Docker 容器和数据 |
| `./启动开发环境.ps1 -DockerOnly` | 只启动 Docker 中间件，便于在 IDEA 调试 |

重建前先执行 `-Stop`。手动运行的后端占用端口时，请从原启动工具停止对应实例。后端启动时，认证服务检查 `GET /` 的响应正文，其余服务使用开发参数 `--xhs.dev.readiness=true` 启用 `GET /_dev/ready`，检查 Spring 就绪状态和服务名。独立从 IDE 启动时也需添加此参数才能通过该项检查。

中间件端口最多等待 180 秒，应用最多等待 300 秒。应用提前退出或检查超时会停止本轮新开的应用，保留中间件和复用的前端。构建日志在 `logs/dev/build.log`，应用日志在 `logs/dev/<服务名>.log`。检查仅在启动和手动执行时运行，不覆盖业务表结构或每条业务链路。新库还需按[通知服务说明](backend/notification/README.md)初始化相关业务表。

新检出时，从 [credentials.example.yml](config/credentials.example.yml) 复制出 `config/credentials.local.yml`。填写带双引号的值，现有环境使用原来各服务的实际凭据。真实文件已加入 Git 忽略列表。

在 IDEA 直接运行后端服务的主类即可，项目根目录、`backend` 目录和服务模块目录都能找到这份 YAML。显式启用 `prod` 或 `test` profile 时，Spring 跳过这份本地文件。

使用 Maven 插件生成 Mapper 时，在仓库根目录运行 `./dev.ps1 generate comment`。同一脚本还支持 `auth` 和 `user`。当前评论服务和生成器使用后端 MySQL 的 `xiaohongshu_auth` 库，`t_comment` 位于该库。若评论库迁到别处，配置 `COMMENT_DB_URL`，需要时配置 `COMMENT_DB_USERNAME` 和 `COMMENT_DB_PASSWORD`。生成命令会更新对应模块的生成文件。

旧版 PostgreSQL 需要 `legacy` profile，通过 `./dev.ps1 compose --profile legacy up -d` 启动，继续使用原数据卷。

MySQL 地址为 `127.0.0.1:13306`，Redis 地址为 `127.0.0.1:6379`。MinIO、Nacos 和 RocketMQ 的管理/连接地址见下方各服务说明。

## XXL-JOB 3.4.2

调度中心使用官方 `xuxueli/xxl-job-admin:3.4.2` 镜像，并复用本地 MySQL，在独立的 `xxl_job` 数据库中存储调度信息。MySQL 容器首次启动时会从官方 3.4.2 SQL 初始化调度数据库；数据库已存在时会保留现有数据。

```powershell
./dev.ps1 compose up -d xxl-job-admin
./dev.ps1 compose ps mysql xxl-job-admin
./dev.ps1 compose logs --tail 100 xxl-job-admin
```

管理页面为 [http://127.0.0.1:18083](http://127.0.0.1:18083)，初始账号密码为 `admin` / `123456`。本地执行器的 Admin 地址为 `http://127.0.0.1:18083`，AccessToken 为 `default_token`。停止平台运行 `./dev.ps1 compose stop xxl-job-admin`；调度数据库保留在现有 MySQL 数据卷中。

## ZooKeeper 3.9.7

根目录 Compose 提供 ZooKeeper 单机开发实例，客户端端口绑定 `127.0.0.1:2181`。快照和事务日志分别保存在 `xiaohongshu_zookeeper-data` 与 `xiaohongshu_zookeeper-datalog` 命名卷中。该实例未配置认证，仅适合本机开发。

```powershell
./dev.ps1 compose up -d zookeeper
./dev.ps1 compose ps zookeeper
./dev.ps1 compose logs --tail 50 zookeeper
```

客户端连接地址为 `127.0.0.1:2181`。需要在容器中使用 ZooKeeper CLI 时运行 `docker exec -it xiaohongshu-zookeeper zkCli.sh -server 127.0.0.1:2181`，然后可执行 `ls /` 查看根节点，输入 `quit` 退出。停止实例运行 `./dev.ps1 compose stop zookeeper`；普通 `./dev.ps1 compose down` 会保留数据卷。此 ZooKeeper 服务目前独立运行，不是本仓库 Nacos 或 RocketMQ 服务的启动依赖。

### 通过 Maven 启动 ID 生成器

首次在本机使用 Maven 启动 ID 生成器时，从仓库根目录执行以下命令。先单独安装 `third_party/Leaf` 的父 POM，再通过后端聚合构建安装 `leaf-core` 和服务所需的本地模块。`-N` 表示只安装 Leaf 父 POM。

```powershell
mvn -N -f third_party/Leaf/pom.xml install
mvn -f backend/pom.xml -pl distributed-id-generator/distributed-id-generator-biz -am '-DskipTests' install
mvn -f backend/distributed-id-generator/distributed-id-generator-biz/pom.xml spring-boot:run
```

默认使用本地 ZooKeeper（`127.0.0.1:2181`），HTTP 端口为 `8089`。已经运行同一服务时，先结束旧实例再用默认端口启动。

如果启动时在 `CreateBuilder.creatingParentsIfNeeded()` 报 `NoSuchMethodError`，执行 `mvn -f third_party/Leaf/leaf-core/pom.xml clean '-DskipTests' install`，用当前配置的 Curator 版本重新编译并安装 `leaf-core`。

## Cassandra 5

根目录 Compose 启动 Cassandra 单节点开发实例，CQL 原生协议绑定 `127.0.0.1:9042`，数据保存在 `xiaohongshu_cassandra-data` 命名卷中。该开发实例未启用认证，只应在本机使用。

```powershell
./dev.ps1 compose up -d cassandra
./dev.ps1 compose logs --tail 50 cassandra
docker exec -it xiaohongshu-cassandra cqlsh
```

进入 `cqlsh` 后可执行 `DESCRIBE KEYSPACES;` 查看 keyspace，输入 `exit` 退出。停止容器使用 `./dev.ps1 compose stop cassandra`，数据会保留在命名卷；删除容器或执行普通 `./dev.ps1 compose down` 不会删除卷。

KV 服务默认连接 `xiaohongshu_kv` keyspace。首次启动服务前创建该 keyspace：

```powershell
docker exec xiaohongshu-cassandra cqlsh -e "CREATE KEYSPACE IF NOT EXISTS xiaohongshu_kv WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};"
```

本地开发 profile 会按 `@Table` 实体创建缺失的数据表。生产 profile 关闭自动建表，部署迁移需创建 `kv_entry (kv_key text PRIMARY KEY, value text, updated_at timestamp)`。KV 服务通过 `GET /kv/{key}` 读取、`PUT /kv/{key}` 写入、`DELETE /kv/{key}` 删除；写入 JSON 示例：`{"value":"hello"}`。连接地址、端口、数据中心及 keyspace 可用 `KV_CASSANDRA_CONTACT_POINTS`、`KV_CASSANDRA_PORT`、`KV_CASSANDRA_DATACENTER` 和 `KV_CASSANDRA_KEYSPACE` 覆盖。

笔记正文接口使用 KV 服务的 `/kv/note/content/*` 路由。

| POST 路径后缀 | 请求 JSON | 响应 `data` 字段 |
| --- | --- | --- |
| `/add` | `{"uuid":"<正文 UUID>","noteId":"<笔记 UUID>","content":"..."}` | `uuid`、`noteId` |
| `/find` | `{"uuid":"<正文 UUID>"}` | `uuid`、`noteId`、`content` |
| `/update` | `{"uuid":"<正文 UUID>","content":"..."}` | 无 |
| `/delete` | `{"uuid":"<正文 UUID>"}` | 无 |

调用方在新增时生成正文 `uuid`，之后用同一个值查询、更新或删除。JMeter 新增压测脚本会为每次请求生成正文 UUID，可通过 `-JparentNoteId=<笔记 UUID>` 指定关联笔记。

正文表为 `note_content_uuid (id uuid PRIMARY KEY, note_id uuid, content text)`。旧 `note_content` 表保留作迁移回退；已有正文需按 id/content 迁移，旧行没有可确认的父笔记 UUID 时，目标行的 `note_id` 留空，不要把旧数值 ID 直接转成 UUID。

### 通过网关联调笔记

启动 Cassandra 和 Nacos 后，先启动 `KvServiceApplication`（8085），再启动 `NoteServiceApplication`（8087）和 `GatewayApplication`（8081）。三个服务需要使用同一个 Nacos 命名空间。登录接口还需要 Auth 服务。

Apifox 使用 `http://localhost:8081/api/notes` 和请求头 `Authorization: Bearer <登录 Token>`。新增后从响应中取 `data.noteId` 进行查询、修改和删除。

开发环境启动 KV 时会创建缺失的 `stored_note` 表。生产环境关闭自动建表时，在 KV 配置的 keyspace 中执行以下 CQL：

```sql
CREATE TABLE IF NOT EXISTS stored_note (
    owner_id bigint,
    id uuid,
    content text,
    PRIMARY KEY ((owner_id, id))
);
```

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
./dev.ps1 compose up -d --build elasticsearch
curl.exe -fsS http://127.0.0.1:9200/_cat/plugins?v
```

用 `_analyze` 验证中文分词：

```powershell
curl.exe -fsS -X POST http://127.0.0.1:9200/_analyze `
  -H "Content-Type: application/json" `
  -d '{"analyzer":"ik_max_word","text":"中华人民共和国国歌"}'
```

创建用户索引（需先启动 Elasticsearch）：

```powershell
curl.exe -fsS -X PUT http://127.0.0.1:9200/user `
  -H "Content-Type: application/json" `
  --data-binary "@docker/elasticsearch/user-index.json"
```

升级 Elasticsearch 时，同时更新 `docker/elasticsearch/Dockerfile` 与根目录 `compose.yml` 的版本，并确保 IK 发布端提供对应版本；插件与集群版本不匹配时节点无法启动。

### 自定义词典热更新

IK 插件从 Search 服务获取远程扩展词典。Search 服务需允许 Elasticsearch 容器访问主机上的 `8086` 端口；默认仅绑定 `127.0.0.1`，开发时启动 Search 前设置：

```powershell
$env:SEARCH_BIND_ADDRESS = '0.0.0.0'
```

`PUT /api/search/ik/dictionary` 全量替换词典，`GET /api/search/ik/dictionary` 查看当前词条。请求示例：

```powershell
curl.exe -X PUT http://127.0.0.1:8081/api/search/ik/dictionary `
  -H "Content-Type: application/json" `
  -d '{"words":["小红书","热重载词条"]}'
```

默认本地网关端口是 `8081`；直接访问 Search 时使用 `http://127.0.0.1:8086/search/ik/dictionary`。发送 `{"words":[]}` 可清空自定义词典。ES 容器请求的纯文本源为 `http://host.docker.internal:8086/search/ik/dictionary/remote`，由 `docker/elasticsearch/IKAnalyzer.cfg.xml` 配置。IK 依据 `Last-Modified` 和 `ETag` 轮询词典并热加载；生效时间由插件轮询周期决定。词典默认保存在 Search 进程工作目录下的 `backend/data/ik/custom.dic`，也可通过 `IK_DICTIONARY_PATH` 指定其他持久化路径。

## Canal 笔记增量索引

Search 服务中的 Canal TCP 消费器订阅 `t_note` 行变更，并将笔记写入 `xhs-search-documents`。`INSERT`/`UPDATE` 使用 `note:{id}` 作为稳定文档 ID；硬删除和 `visible != 0` 会删除文档。正文 UUID 通过 KV 服务取回，JSON 正文中的 `content` 与 `tags` 会分别进入全文和标签字段。消费批次只有在事件处理及 ES 写入成功后才 ACK，失败时回滚并重连，因而允许重复投递。

本地 MySQL Compose 配置了 ROW binlog 和 FULL 行镜像。Compose 会启动 Canal Server `v1.1.8`，监听本机 `11111`，将 MySQL 中的 `t_note` 变更交给 Search 服务。单机静态配置不需要 Canal Admin；Admin 用于集中管理多实例配置。启动前在 `config/credentials.local.yml` 中设置独立的 `CANAL_DB_PASSWORD`；MySQL 容器每次启动时会创建只读 `canal` 账号，授予目标 schema 和 `performance_schema` 的 SELECT 权限及全局复制权限。Canal 的 MySQL `serverId` 使用 `1234`，与 MySQL 的 `1` 不冲突。

```powershell
$env:CANAL_ENABLED = 'true'
$env:CANAL_HOST = '127.0.0.1'
$env:CANAL_PORT = '11111'
$env:CANAL_DESTINATION = 'example'
$env:CANAL_SUBSCRIBE = 'xiaohongshu\\.t_note'
$env:SEARCH_ELASTICSEARCH_URIS = 'http://127.0.0.1:9200'
```

本机 Search 的 `dev` profile 默认启用 Canal，订阅 schema 由 `MYSQL_DATABASE` 决定，默认配置为 `xiaohongshu_auth.t_note`。如果 Search 在容器中运行，应将 Canal 地址改为容器网络中的 `canal:11111`。

首次配置或启动 Canal 时运行 `./dev.ps1 compose up -d canal`；查看服务状态和日志运行 `./dev.ps1 compose ps canal` 与 `./dev.ps1 compose logs --tail 100 canal`。

### Logstash JDBC 定时增量索引（可选）

仓库还提供一条独立的 Logstash JDBC 示例管道，定时读取 `t_note` 和 `t_user`，写入 `note` 索引。它不会写入 Search 服务正在使用的 `xhs-search-documents`。JDBC 游标使用两张表更新时间的较大值，并保存在 Docker named volume `logstash-state` 中；重建容器不会丢失游标。相同游标时间的记录会被再次读取，ES 使用笔记 ID 作为文档 ID，因此重复写入是幂等的。

用户索引有独立管道，读取 `t_user` 的用户资料和 `update_time`，写入 `user` 索引；其游标文件与笔记管道互相独立。SQL 使用索引映射中的 `xiaohashu_id` 字段名，并对非正常状态或已软删除用户执行 ES 删除。

先在被忽略的 `docker/logstash/logstash.env` 中设置 `JDBC_URL`、`JDBC_USER` 和 `JDBC_PASSWORD`（连接地址应从容器访问 MySQL，例如 `host.docker.internal:13306`），然后启动可选 profile：

```powershell
./dev.ps1 compose --profile search-index up -d --build logstash-note-index
./dev.ps1 compose --profile search-index logs -f logstash-note-index
./dev.ps1 compose --profile search-index up -d logstash-user-index
./dev.ps1 compose --profile search-index logs -f logstash-user-index
```

SQL 会将不可见、非已发布或作者已软删除的笔记从 `note` 索引删除。JDBC 轮询无法发现 `t_note` 的硬删除，也无法提供 Canal 的 binlog 事件语义；若要求覆盖硬删除或实时同步，请使用上面的 Canal 管道。该 Logstash 管道不会自动创建索引映射，使用前需按目标环境创建 `note` 索引。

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
| 登录凭据 | `config/credentials.local.yml` 中的 `MINIO_ROOT_USER` 和 `MINIO_ROOT_PASSWORD` |
| 数据卷 | `minio_minio-data`，挂载至容器内的 `/data` |
| 重启策略 | `unless-stopped` |

从仓库根目录启动 MinIO 并检查是否返回 HTTP 200。

```powershell
./dev.ps1 compose up -d minio
./dev.ps1 compose ps minio
curl.exe -fsS -o NUL -w "HTTP %{http_code}\n" http://127.0.0.1:19000/minio/health/live
./dev.ps1 compose logs --tail 50 minio
```

停止服务使用 `./dev.ps1 compose stop`，数据保留在原命名卷中。

### 启动项目的对象存储服务

在项目根目录运行以下命令启动对象存储服务，服务默认监听 `127.0.0.1:8083`，启动时创建 `xiaohongshu` 存储桶。

```powershell
$env:STORAGE_TYPE = 'minio'
cd backend
mvn -pl oss/oss-biz -am package -DskipTests
java -jar oss/oss-biz/target/oss-biz-0.0.1-SNAPSHOT.jar
```

内部接口 `POST /objects` 接受 multipart 字段 `file` 并返回对象 key，`GET /objects/{key}` 以附件形式下载。文件上限为 20 MB。可通过 `MINIO_ENDPOINT`、`MINIO_BUCKET`、`STORAGE_PORT` 和 `STORAGE_BIND_ADDRESS` 配置服务。保持对象存储服务仅对网关及可信内网开放。

`STORAGE_TYPE` 用于选择存储后端，默认是 `minio`，使用阿里云 OSS 时显式设为 `aliyun`。`storage.type` 由启动时条件选择策略，切换提供方后需要重启对象存储服务。

上传入口通过 `FileProcessingStrategyFactory` 选择普通文件、图片或视频策略。新增处理类型时，实现 `FileProcessingStrategy` 并注册为 Spring Bean，调用入口按 `type()` 的返回值选用。策略负责大小校验和内容类型识别，存储后端由 `STORAGE_TYPE` 配置。

对象存储服务监听与服务注册使用相同的 Nacos 地址、命名空间和分组，服务名为 `object-storage`。服务默认注册本机地址 `127.0.0.1`；跨主机或容器部署时通过 `NACOS_DISCOVERY_IP` 设置网关可达的实例地址，并设置可达的 `STORAGE_BIND_ADDRESS`。可用 `NACOS_DISCOVERY_ENABLED=false` 禁用发现，或用 `NACOS_DISCOVERY_REGISTER_ENABLED=false` 只禁用注册。

对象存储服务监听 Nacos 的 `object-storage.yaml`。发布 `minio.endpoint`、`minio.bucket` 或 MinIO 凭据后，刷新作用域会重建 MinIO 客户端并确保新桶存在；正在进行的单次多步操作会继续使用同一客户端和桶。切换存储位置前先迁移原对象并保留对象 key。`storage.type` 在启动时选择策略，切换提供方需要重启。MinIO 凭据通过 `MINIO_ROOT_USER` 和 `MINIO_ROOT_PASSWORD` 注入，不要写入版本库。

用户服务通过 `FileFeignApi` 按 Nacos 服务名 `object-storage` 调用对象存储。未启用服务发现时，可在用户服务进程中通过 `USER_STORAGE_URL=http://127.0.0.1:8083` 配置内部地址。客户端通过网关验证上传。

```powershell
curl.exe -fsS http://127.0.0.1:8081/api/upload/single -H "Authorization: Bearer $env:XHS_LOGIN_TOKEN" -F "file=@image.jpg"
```

### 密码登录与用户服务

认证服务通过 Feign 调用用户服务的内部接口 `POST /internal/users/by-phone`，请求体为 `{"phone":"13800000000"}`。接口返回有效账号的用户主键和 BCrypt 哈希，查询不到时返回空数据。接口仅供服务间使用，部署时使用私有网络或 HTTPS，并在认证服务和用户服务进程中注入同一随机密钥 `USER_LOGIN_LOOKUP_TOKEN`。用户服务通过 `X-User-Lookup-Token` 请求头校验该密钥。

认证服务默认通过 Nacos 按服务名 `user` 寻址。本机直连时可在认证服务进程中设置 `AUTH_USER_URL=http://127.0.0.1:8084`。

## 阿里云 OSS

预先创建私有 Bucket，为对象存储服务的 RAM 身份在该 Bucket 的对象范围内授予 `oss:PutObject`、`oss:GetObject` 和 `oss:DeleteObject`。删除权限用于清理上传失败时可能已经写入的视频和封面。对象上传通过 OSS Java SDK 使用 V4 签名。[阿里云 OSS Java SDK 文档](https://www.alibabacloud.com/help/en/oss/developer-reference/oss-java-sdk/)

在启动 `oss-biz` 的进程中设置以下环境变量，再按上节的 Maven 和 Java 命令启动服务。AccessKey 从部署平台的密钥配置注入。

| 环境变量 | 用途 |
| --- | --- |
| `STORAGE_TYPE` | 设为 `aliyun` |
本地 Redis 监听 `127.0.0.1:6379`，认证使用 `config/credentials.local.yml` 中的 `REDIS_PASSWORD`。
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

## Redis 7.4

本地 Redis 监听 `127.0.0.1:6379`，认证使用 `config/credentials.local.yml` 中的 `REDIS_PASSWORD`。数据保存在 `xiaohongshu-redis-data` 卷中。镜像基于 Redis 7.4.12，并内置 redis-roaring v1.7.5 和 RedisBloom v2.8.24。笔记 Snowflake ID 点赞位图必须使用 `R64.GETBIT` / `R64.SETBIT`；`R.*` 只支持 32 位 offset。Redis 7.4 是 Roaring 模块声明的完整功能兼容版本；RedisBloom 提供评论点赞用的 `BF.*` 命令。

```powershell
./dev.ps1 compose up -d redis
./dev.ps1 compose logs --tail 50 redis
docker exec -it xiaohongshu-redis redis-cli --askpass
```

认证服务可通过 `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` 和 `REDIS_DATABASE` 覆盖连接配置。

启动 Redis 后，在 `backend` 目录运行真实的 Redis 读写测试。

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
| 密码 | `config/credentials.local.yml` 中的 `MYSQL_ROOT_PASSWORD` |
| 数据库 | `xiaohongshu_auth` |
| 数据卷 | `xiaohongshu-mysql8-data` |

以上密码仅用于当前本地开发容器。该文档包含凭据，分享或提交前应移除密码；远程环境请使用单独的账号和密码。端口仅绑定本机，不能从其他机器直接访问。容器配置了 `unless-stopped` 重启策略。

### 查看与管理

```powershell
./dev.ps1 compose up -d mysql
./dev.ps1 compose logs --tail 50 mysql
docker exec -it xiaohongshu-mysql8 mysql -uroot -p
```

在 MySQL 客户端执行 `SHOW DATABASES;` 查看数据库。

### 认证服务连接

认证服务默认使用 `local` profile。连接地址取自本地 YAML 的 `AUTH_DB_URL`，账号和密码取自 `DB_USERNAME` 和 `MYSQL_ROOT_PASSWORD`。从 IDEA 运行认证服务前先启动 MySQL 和 Redis。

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

后端业务服务默认通过各模块的 `bootstrap.yml` 注册到 `127.0.0.1:8848` 的 `DEFAULT_GROUP`，并导入表中的 Data ID。通知服务名为 `notification`，默认端口为 `8092`。使用 Nacos 3.x，服务端的 8848 和 9848 端口需要对客户端可达。

| 服务名 | Data ID | 导入覆盖变量 |
| --- | --- | --- |
| `auth` | `auth.yaml` | `NACOS_CONFIG_IMPORT` |
| `gateway` | `gateway.yaml` | `GATEWAY_NACOS_CONFIG_IMPORT` |
| `user` | `user.yaml` | `USER_NACOS_CONFIG_IMPORT` |
| `comment` | `comment.yaml` | `COMMENT_NACOS_CONFIG_IMPORT` |
| `user-relation` | `user-relation.yaml` | `USER_RELATION_NACOS_CONFIG_IMPORT` |
| `note` | `note.yaml` | `NOTE_NACOS_CONFIG_IMPORT` |
| `count` | `count.yaml` | `COUNT_NACOS_CONFIG_IMPORT` |
| `search` | `search.yaml` | `SEARCH_NACOS_CONFIG_IMPORT` |
| `data-align` | `data-align.yaml` | `DATA_ALIGN_NACOS_CONFIG_IMPORT` |
| `notification` | `notification.yaml` | `NOTIFICATION_NACOS_CONFIG_IMPORT` |
| `object-storage` | `object-storage.yaml` | `STORAGE_NACOS_CONFIG_IMPORT` |
| `kv` | `kv.yaml` | `KV_NACOS_CONFIG_IMPORT` |
| `distributed-id-generator` | `distributed-id-generator.yaml` | `ID_GENERATOR_NACOS_CONFIG_IMPORT` |

### Data ID 命名迁移

所有服务统一使用 `<服务名>.yaml`。旧 Data ID 到新名称的映射如下：

| 服务 | 旧 Data ID | 新 Data ID |
| --- | --- | --- |
| `auth` | `xiaohashu-auth` | `auth.yaml` |
| `gateway` | `gateway.properties` | `gateway.yaml` |
| `user` | `user.properties` | `user.yaml` |
| `comment` | `comment.properties` | `comment.yaml` |
| `user-relation` | `user-relation.properties` | `user-relation.yaml` |
| `note` | `note.properties` | `note.yaml` |
| `count` | `count.properties` | `count.yaml` |
| `search` | `search.properties` | `search.yaml` |
| `data-align` | `data-align.yaml` | `data-align.yaml` |
| `notification` | `notification.yaml` | `notification.yaml` |
| `object-storage` | `object-storage.properties` | `object-storage.yaml` |
| `kv` | `kv.properties` | `kv.yaml` |
| `distributed-id-generator` | `distributed-id-generator.properties` | `distributed-id-generator.yaml` |

迁移时先从旧 Data ID 导出配置；对 `.properties` 内容转换为等价 YAML 并检查列表、特殊字符、占位符和多行值，再以 YAML 格式发布新 Data ID。所有新配置发布并核对后，逐个重启服务，确认日志加载了新 Data ID 且关键配置生效。保留旧配置用于回滚，确认所有环境完成切换后再删除旧 Data ID。回滚时可用对应的 `*_NACOS_CONFIG_IMPORT` 环境变量临时指定旧 Data ID；认证服务使用 `NACOS_CONFIG_IMPORT`。

连接参数可通过 `NACOS_SERVER_ADDR`、`NACOS_NAMESPACE`（命名空间 ID）、`NACOS_GROUP`、`NACOS_USERNAME` 和 `NACOS_PASSWORD` 设置。认证配置中心还支持 `NACOS_ACCESS_KEY` 和 `NACOS_SECRET_KEY`。凭据通过部署环境注入。跨主机或容器部署时，`NACOS_DISCOVERY_IP` 应设置为网关可达的实例地址，服务监听地址也应保证该地址可达。本机默认注册 `127.0.0.1`。

无 Nacos 的本机启动可设置 `NACOS_DISCOVERY_ENABLED=false`，并在网关进程中设置 `AUTH_SERVER`、`USER_SERVER`、`STORAGE_SERVER` 为相应 HTTP 地址。动态导入默认允许使用本地配置启动，开启服务注册时仍需能连接 Nacos。

在对应命名空间和分组中新建 Data ID `auth.yaml`，配置格式选择 YAML，例如：

```yaml
auth:
  rate-limit:
    send:
      ip-max: 37
```

此示例将验证码发送的单 IP 请求上限设为每小时 37 次。登录后通过网关调用 `GET /api/test` 可查看当前阈值。按实际流量，可分别配置 `auth.rate-limit.send`、`auth.rate-limit.code`、`auth.rate-limit.password` 下的 `phone-max`、`ip-max`、`phone-seconds`、`ip-seconds`，均为正整数。默认依次为：发送 1/30 次、10/3600 秒；验证码和密码验证均为 5/30 次、900/900 秒（每组分别对应手机号/IP）。验证码默认有效 3 分钟，重发会替换旧码并重新计算有效期。成功请求也计入额度；计数采用首次请求起的固定窗口。修改阈值后沿用已有计数和窗口；修改窗口时已有键的过期时间不变，新的窗口长度从键过期后生效。

发布更新后，认证服务中的限流组件及测试接口会刷新。更换前缀会使用新的 Redis 键，原有限流计数不再沿用，因此不要把频繁更换前缀作为常规调参方式。数据库连接池、Redis 连接、Sa-Token 等其他组件的配置并不因此保证运行时生效。

默认导入为 `optional:nacos:auth.yaml?refreshEnabled=true&preference=remote`，Nacos 或配置缺失时允许使用本地配置启动；生产环境若必须依赖远程配置，可设置 `NACOS_CONFIG_IMPORT=nacos:auth.yaml?refreshEnabled=true&preference=remote`，使首次加载失败时启动失败。远程配置优先于本地配置；可用该变量覆盖 Data ID 和导入参数；同时请为不同环境使用独立命名空间或分组。测试配置禁用 Nacos，避免依赖外部配置中心。

## API 网关与鉴权

网关模块 `backend/gateway` 默认监听 `8081`，转发时移除 `/api` 前缀。认证和其他通用请求默认使用 `lb://auth`，用户资料路由使用 `lb://user`，媒体路由使用 `lb://object-storage`。可通过 `AUTH_SERVER`、`USER_SERVER` 和 `STORAGE_SERVER` 覆盖上游地址。跨容器部署时可设置 `AUTH_BIND_ADDRESS=0.0.0.0`，并通过私有网络和防火墙限制认证服务只接受网关访问。

从 `backend` 目录构建并分别启动认证服务和网关：

```powershell
mvn -pl auth/auth-biz,gateway -am package -DskipTests
java -jar auth/auth-biz/target/auth-biz-0.0.1-SNAPSHOT.jar
# 在另一个终端运行
java -jar gateway/target/gateway-0.0.1-SNAPSHOT.jar
```

前端使用同源 `/api`。Vite 默认转发到 `http://127.0.0.1:8081`，生产 Nginx 容器默认转发到 `http://gateway:8081`。可在相应进程或容器中设置 `GATEWAY_SERVER` 指定网关的协议、主机和端口。认证服务、用户服务和网关的 Sa-Token 会话使用同一 Redis 实例及数据库编号。网关从用户服务使用的 MySQL 库读取会话版本。按进程配置 `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD` 和 `REDIS_DATABASE`。

网关对 `/api/**` 校验登录。公开接口的 HTTP 方法和路径由 `PublicAuthRoutes` 定义。受保护接口使用 `Authorization: Bearer <token>`，令牌来自认证服务登录响应的 `data`。

网关自身的错误响应包含 `success`、`errorCode`、`message` 和 `data`。缺少凭证、格式错误和会话失效均返回 HTTP 401，提示随原因变化。鉴权依赖不可用返回 503，连接上游失败返回 502。下游已返回的状态码和响应体直接转发。

网关丢弃客户端传入的 `userId` 请求头。受保护请求通过鉴权后，网关将 Sa-Token 会话中的用户 ID 写入转发请求的 `userId` 请求头。公开接口的转发请求省略该请求头。下游仅在确认请求来自网关时使用该请求头，并继续校验角色和资源权限。请求头键名由公共模块的 `GlobalConstants.USER_ID_HEADER` 定义。

网关可从 `gateway.yaml` 加载路由配置。配置订阅会刷新 Spring 环境，具体组件是否重新加载取决于该组件的刷新机制。数据库连接设置在重启时应用。

注意：认证服务默认不信任客户端转发的 IP 请求头，经过网关后其 IP 限流会把网关地址当作客户端地址，多位用户可能共享同一 IP 限额。部署时须按实际代理拓扑配置可信代理链，限制认证服务只能从可信网关访问，并确保边界代理清除或安全重建外部转发头；不要直接信任客户端提供的 `X-Forwarded-For`。部署后从两个不同来源及伪造转发头分别请求，核对 Redis 限流键是否对应真实来源，再按共享网络规模和流量调整 IP 阈值。当前仓库没有确定的生产代理拓扑，默认不会自动启用转发头解析。

## RocketMQ 5.5.0

本地开发通过根目录的 `compose.yml` 启动 RocketMQ NameServer 和单节点 Broker，数据和日志保存在 Docker 命名卷。服务仅绑定本机：NameServer `127.0.0.1:9876`，Broker `127.0.0.1:10911`（另有快速通道 10909）。Broker 通告地址为 `host.docker.internal`，供宿主机与容器内的管理面板访问；远程部署须调整通告地址、端口、安全及认证配置。Broker 容器启动时设置数据卷权限，随后切换到 rocketmq 用户运行。

```powershell
./dev.ps1 compose up -d namesrv broker rocketmq-dashboard
./dev.ps1 compose ps namesrv broker rocketmq-dashboard
docker logs --tail 50 xiaohongshu-rocketmq-broker
./dev.ps1 compose stop namesrv broker rocketmq-dashboard
```

RocketMQ Dashboard 2.1.0 源码保存在 `docker/rocketmq/dashboard-source`，来自 [Apache RocketMQ Dashboard](https://github.com/apache/rocketmq-dashboard/tree/rocketmq-dashboard-2.1.0)，使用 Apache License 2.0。Compose 使用对应的 `apacherocketmq/rocketmq-dashboard:2.1.0` 镜像，管理页面为 [http://127.0.0.1:18082](http://127.0.0.1:18082)。Broker 通告 `host.docker.internal`，使 Dashboard 容器和宿主机客户端都能访问 Broker。控制台未配置登录认证，仅绑定本机，不要将端口暴露到公网。

评论服务消费者使用 RocketMQ 客户端按批拉取评论发布消息，并调用 KV 服务的批量接口写入 Cassandra。开发配置默认启用消费者，每批最多 30 条，使用 `CLUSTERING` 模式让同一消费组的评论服务实例分摊消息；消费失败最多重试 16 次。启动本地开发环境前先运行 NameServer 和 Broker；如需临时禁用，可将 `ROCKETMQ_ENABLED=false` 或 `ROCKETMQ_COMMENT_CONSUMER_ENABLED=false`。可用 `ROCKETMQ_COMMENT_CONSUMER_BATCH_SIZE`、`ROCKETMQ_COMMENT_CONSUMER_MESSAGE_MODEL` 和 `ROCKETMQ_COMMENT_CONSUMER_MAX_RECONSUME_TIMES` 调整批次大小、消费模式和重试次数。生产配置未启用该消费者。批量写入使用按正文 ID 覆盖的 Cassandra 写入，重试时可安全重放。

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

### 笔记点赞关系批量写库与计数

启动新版笔记服务前，在笔记服务连接的 MySQL 数据库执行
`backend/note/note-biz/src/main/resources/db/note-unlike-persistence.sql`，并创建 Topic：

```powershell
docker exec xiaohongshu-rocketmq-broker sh mqadmin updateTopic -n namesrv:9876 -b 127.0.0.1:10911 -t NoteUnlikeTopic
```

笔记服务使用 Redis Roaring64 位图精确校验用户点赞状态，并在同一个 Lua 脚本内更新位图、用户点赞 ZSet 和 Redis outbox。位图首次使用时从当前 Redis ZSet 或 `t_note_like` 关系表重建；ZSet 继续供点赞列表和其他关系读取使用。点赞事件发布器按笔记 ID 有序发送到 `NoteUnlikeTopic`。设置 `ROCKETMQ_NOTE_CONSUMER_ENABLED=true` 后，笔记关系消费者通过原生 RocketMQ 有序批量回调，在单个事务内批量插入/删除点赞关系并刷新批次内的笔记计数。计数服务以独立消费者组并行订阅同一 Topic，通过 Redis Lua 更新计数。

Outbox 依赖 Redis 持久化。计数服务的 Redis 点赞数需要从现存点赞关系回填后再作为全量计数使用；上线期间尚未完成回填的计数仅反映回填后的 MQ 事件。

### 评论点赞与缓存广播

启动评论服务前，确认评论数据库已有 `t_comment.heat`、`t_comment_like` 和
`t_comment_like_event_state`，并创建点赞写库和评论详情缓存广播 Topic：

```powershell
docker exec xiaohongshu-rocketmq-broker sh mqadmin updateTopic -n namesrv:9876 -b 127.0.0.1:10911 -t CommentLikeUnlikeTopic
docker exec xiaohongshu-rocketmq-broker sh mqadmin updateTopic -n namesrv:9876 -b 127.0.0.1:10911 -t DeleteCommentDetailLocalCacheTopic
```

Broker 默认关闭自动创建 Topic，因此评论点赞消费者和缓存广播消费者订阅前必须显式创建对应路由。评论点赞事件经 Redis outbox 按用户和评论有序投递；数据库以事件序号拒绝迟到的旧事件。`t_comment_like` 保存点赞关系，事件序号水位保存在独立的 `t_comment_like_event_state` 表。评论热度 `heat` 当前以点赞关系数初始化并随点赞/取消点赞同步更新，一级评论列表按 `heat` 倒序排列。

## 认证与权限规则

密码接口均为 JSON POST：`/user/password/set`（已登录，提交 `code`、`password`，验证码发往账号绑定手机号，仅允许首次设置）、`/user/password/change`（已登录，提交 `oldPassword`、`password`）、`/user/password/reset`（无需登录，提交 `phone`、`code`、`password`）。验证码通过现有发送接口获取，只能使用一次；找回不会自动创建账号。新密码长度为 8–72 个字符且 UTF-8 不超过 72 字节。密码事务提交后，所有旧版本会话（包括当前会话）均失效，须重新登录。网关地址须加 `/api` 前缀。

上线前先在认证 MySQL 主库执行一次 `backend/auth/auth-biz/src/main/resources/db/session_version.sql`，再一起更新认证服务和网关。两者都通过 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 连接同一主库，网关只需读取 `t_user` 的 `id` 和 `session_version`。升级前签发且没有版本的会话需要重新登录。

密码哈希和会话版本在同一个 MySQL 事务中更新，回滚时原密码和会话继续有效。认证服务与网关逐次从主库校验版本，版本不符返回 401，版本查询失败返回 503。Redis 中的旧会话按原 TTL 自然过期，密码更新不批量注销 Redis 会话。

网关和认证服务使用同一份公开路径清单，按 HTTP 方法和路径精确匹配。对外公开入口包括 `GET /api/`、`GET /api/user/doLogin`、`POST /api/user/doLogin`、`POST /api/login`、`POST /api/user/register`、`POST /api/user/password/reset`、`POST /api/verification/code/send` 和 `GET /api/user/isLogin`。退出登录 `POST /api/user/logout` 需要有效会话。

`user` 为普通用户，初始化权限包括 `note:publish`、`comment:publish`；笔记及评论发布接口尚未实现，权限码本身不会创建功能。`admin` 为管理员，初始化拥有上述权限和 `admin:diagnostics`，后者限制认证服务现有的 `GET /test2`、`POST /test2` 诊断接口；`GET /test` 只要求登录。没有自动赋予管理员角色的注册流程，也没有管理员账号管理接口。角色及权限由数据库查询，权限撤销后下一次权限检查即生效。Token 身份校验不会自动查询账号是否被禁用；禁用账号时应同时使其现有会话失效。

数据库初始化脚本见 `backend/auth/auth-biz/src/main/resources/db/permissions.sql`，可重复执行，但它会补回脚本定义的角色权限，若有意撤销过这些权限请勿直接重跑。脚本只创建角色及权限，不会指定管理员账号；请先确认具体用户，再由受信任的数据库管理员分配 `admin` 角色。认证服务即使经网关保护，也应限制直接网络访问；网关只检查登录，细粒度权限由业务服务执行。

### 当前版本的刷新兼容修复

Spring Cloud Alibaba 2025.0.0.0 在 `spring.config.import` 加载配置时存在刷新属性源不匹配的问题。各服务共用 `backend/framework/nacos-config-compat` 中的 `NacosConfigDataLoader`，并在应用类路径中优先加载该类。升级到包含上游修复的兼容正式版本后，应移除兼容模块并重新验证配置刷新。[上游修复 PR #4346](https://github.com/alibaba/spring-cloud-alibaba/pull/4346)

本机 Nacos 3 通过根目录的 `compose.yml` 启动，控制台 http://127.0.0.1:18080，客户端地址 127.0.0.1:8848。Docker 命名卷保存数据和日志，Docker 重启后容器自动启动。该配置仅监听本机且关闭客户端鉴权，只适用于本地开发，不用于生产或对外开放。停止服务使用 `./dev.ps1 compose stop nacos`，不要加 `-v` 以免删除数据卷。

认证服务的 `alarm.type` 默认为 `mail`，可通过环境变量 `ALARM_TYPE` 或上述 Nacos Data ID 中的 `alarm.type` 设置为 `mail` 或 `sms`；配置刷新后会重新选择实现。当前认证服务的两个实现仅记录日志并返回 true，尚未实际发送邮件或短信。此显式导入的 Data ID 不会自动拼接 profile，如需 `auth-dev.yaml`，请通过 `NACOS_CONFIG_IMPORT` 显式指定。

