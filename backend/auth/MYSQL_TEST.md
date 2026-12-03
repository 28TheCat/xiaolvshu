# UserDOMapper MySQL 集成测试

本测试默认跳过；设置 `MYSQL_MAPPER_TEST_URL` 后启用。请只使用独立测试库，库名必须以 `xiaohongshu_mapper_test_` 开头。测试通过事务回滚写入的数据，不会自动创建或删除数据库；请勿使用开发库或生产库。

先在 MySQL 中创建独立测试库并复制待验证环境的用户表结构（不复制数据）：

```sql
CREATE DATABASE xiaohongshu_mapper_test_example CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE TABLE xiaohongshu_mapper_test_example.t_user LIKE xiaohongshu_auth.t_user;
```

然后在 `backend` 目录的 PowerShell 中设置连接信息并运行：

```powershell
$env:MYSQL_MAPPER_TEST_URL = 'jdbc:mysql://127.0.0.1:13306/xiaohongshu_mapper_test_example?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
$env:MYSQL_MAPPER_TEST_USERNAME = '测试库用户名'
$env:MYSQL_MAPPER_TEST_PASSWORD = '测试库密码'
mvn -pl auth -am test '-Dtest=UserDOMapperMySqlIntegrationTest' '-Dsurefire.failIfNoSpecifiedTests=false'
```

测试检查自增 ID、默认值、创建和更新时间、局部资料更新、逻辑删除及删除后的查询和更新。日期类型、默认值和约束取决于复制时的来源表结构；如需验证迁移脚本，应在独立库应用该脚本后运行测试。测试结束后由使用者检查并清理自己创建的测试库。
