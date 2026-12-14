# 笔记正文与通知故障验收

## 部署前检查

在笔记库执行一次 [正文版本迁移](../note/note-biz/src/main/resources/db/note-content-version.sql)。已存在 `content_version_uuid` 时只执行建表语句。所有笔记实例应一起升级，避免旧实例继续按逻辑 UUID 直接访问旧正文。写入新版本后，回退旧代码前需处理版本映射。

`content_uuid` 保持对外标识，`content_version_uuid` 为空时读取原有正文。编辑在行锁内预登记新 UUID，登记使用独立事务，连接池须为嵌套事务留出余量。业务事务删除登记、登记旧版本、更新元数据并写入新 KV 记录。事务提交后只剩旧版本待清理，回滚后只剩新版本待清理。删除笔记也在事务内登记清理。创建、发布仍沿用原逻辑。

清理任务默认每 30 秒扫描 50 条，预留 5 分钟后才开始清理。失败从 30 秒开始退避，最长 1 小时。可用下列查询检查积压。

```sql
SELECT COUNT(*), MIN(retry_at), MAX(attempts) FROM t_note_content_gc;
```

本地 Broker 禁止自动建 Topic。若业务 Topic 缺失，执行以下命令。

```powershell
docker exec xiaohongshu-rocketmq-broker sh mqadmin updateTopic -n namesrv:9876 -b 127.0.0.1:10911 -t NotificationEventTopic -r 4 -w 4
```

## 本地集成测试

依赖仓库本地 MySQL 8、RocketMQ、已连接 Cassandra 的 KV 服务（8085）。只使用专用测试库 `xhs_p1_it`，其中会创建故障触发器、操作待清理 UUID。请勿放入业务数据。测试从 `xiaohongshu_auth` 复制笔记表结构，在 KV 中使用随机 UUID。首次运行在仓库根目录执行以下准备命令。

```powershell
docker exec xiaohongshu-mysql8 sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot -e "CREATE DATABASE IF NOT EXISTS xhs_p1_it"'
docker exec xiaohongshu-rocketmq-broker sh mqadmin updateTopic -n namesrv:9876 -b 127.0.0.1:10911 -t 'XhsP1IT%NotificationEventTopic' -r 1 -w 1
```

在仓库根目录运行。测试默认关闭，需显式启用。

```powershell
$env:XHS_IT_PASSWORD = docker exec xiaohongshu-mysql8 printenv MYSQL_ROOT_PASSWORD
$env:XHS_P1_IT = '1'
try {
    mvn -f backend/pom.xml -fae -pl :notification-biz,:note-biz -am test "-Dtest=NoteContentVersionIT,NotificationOutboxIT" "-Dsurefire.failIfNoSpecifiedTests=false"
} finally {
    Remove-Item Env:XHS_IT_PASSWORD, Env:XHS_P1_IT
}
```

- 正文测试调用本地 KV HTTP 接口，写入后强制回滚 MySQL，确认旧内容仍可读。随后提交新版本，模拟清理调用失败，再恢复真实删除并检查队列归零。
- 通知测试使用独立 RocketMQ 命名空间，验证业务回滚、客户端配置不可达的 NameServer、Broker 确认后删除失败、通知入库失败。恢复后分别检查正常重发与 Broker 重投，确认同一事件最终只有一条通知。
- 验收直接调用发布器和监听器，用真实 MySQL 事务包裹消费。未停止共享 Broker，也未验证整套服务重启、生产分库或多实例并发。
