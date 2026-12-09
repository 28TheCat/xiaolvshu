# Distributed ID Generator

基于美团 Leaf 的分布式 ID 微服务，按 `distributed-id-generator-api` 与 `distributed-id-generator-biz` 拆分。服务端通过 Maven 引入 `leaf-core`，Leaf 源码由 `third_party/Leaf/leaf-core` 提供。

## 接口

- `GET /api/segment/get/{key}`：号段模式，`key` 对应 `leaf_alloc.biz_tag`。
- `GET /api/snowflake/get/{key}`：Snowflake 模式，保留 Leaf 官方 HTTP API 的 `key` 参数。

两种接口均以十进制字符串返回 ID。服务注册名为 `distributed-id-generator`，Nacos 默认地址为 `127.0.0.1:8848`，命名空间为 `xiaohongshu`。地址、命名空间、用户密码可由仓库通用 Nacos 环境变量覆盖。

其他服务依赖 `distributed-id-generator-api` 并启用 `@EnableFeignClients(basePackages = "com.xiaohongshu.idgenerator.api")`，即可注入 `DistributedIdGeneratorClient` 调用上述方法。未设置 `id-generator.url` 时使用 Nacos 服务发现；设置该值可指定固定服务地址。

## 号段模式

1. 在业务数据库运行 `distributed-id-generator-biz/src/main/resources/leaf_alloc.sql`。
2. 给每个业务 key 插入一行，例如：

   ```sql
   INSERT INTO leaf_alloc (biz_tag, max_id, step, description)
   VALUES ('user_id', 1, 2000, '用户主键');
   ```
3. 配置 `LEAF_SEGMENT_ENABLED=true`、`LEAF_JDBC_URL`、`LEAF_JDBC_USERNAME` 和 `LEAF_JDBC_PASSWORD`。

## Snowflake 模式

准备 ZooKeeper，并配置 `LEAF_SNOWFLAKE_ENABLED=true` 和 `LEAF_SNOWFLAKE_ZK_ADDRESS`（例如 `127.0.0.1:2181`）。Snowflake 的 worker ID 由 Leaf 使用 ZooKeeper 分配；实例需使用各自可被 ZooKeeper 节点识别的地址，并确保 `ID_GENERATOR_PORT` 与应用监听端口一致。

未启用的模式不会创建生成器 Bean，对应 API 返回 HTTP 503。两种模式可以同时启用，也可以分别启用。

## 启动

从 `backend` 目录执行：

```powershell
$env:LEAF_SEGMENT_ENABLED = 'true'
$env:LEAF_SNOWFLAKE_ENABLED = 'true'
$env:LEAF_JDBC_URL = 'jdbc:mysql://127.0.0.1:3306/xiaohongshu?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:LEAF_JDBC_USERNAME = 'root'
$env:LEAF_JDBC_PASSWORD = '<database-password>'
$env:LEAF_SNOWFLAKE_ZK_ADDRESS = '127.0.0.1:2181'
mvn -pl distributed-id-generator-biz -am -DskipTests package
java -jar distributed-id-generator/distributed-id-generator-biz/target/distributed-id-generator-biz-0.0.1-SNAPSHOT-exec.jar
```

访问示例：

```text
http://localhost:8089/api/segment/get/user_id
http://localhost:8089/api/snowflake/get/user_id
```
