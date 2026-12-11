package com.xiaohongshu.auth;

import com.xiaohongshu.auth.mapper.generated.UserDOMapper;
import com.xiaohongshu.auth.model.dataobject.UserDO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * 真实 MySQL 环境下的 {@link UserDOMapper} 集成测试（按需启用）。
 * <p>必须通过环境变量 {@code MYSQL_MAPPER_TEST_URL} 指定隔离的测试库（库名需匹配 {@code xiaohongshu_mapper_test_*}），
 * 并配合事务回滚保证不对测试库产生持久副作用。</p>
 */
@EnabledIfEnvironmentVariable(named = "MYSQL_MAPPER_TEST_URL", matches = "jdbc:mysql:.+")
@SpringBootTest(properties = {
        "spring.datasource.url=${MYSQL_MAPPER_TEST_URL}",
        "spring.datasource.username=${MYSQL_MAPPER_TEST_USERNAME}",
        "spring.datasource.password=${MYSQL_MAPPER_TEST_PASSWORD}",
        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver"
})
@Transactional
class UserDOMapperMySqlIntegrationTest {
    /** 待测试的 MyBatis 用户映射器 */
    @Autowired UserDOMapper mapper;
    /** 用于校验当前连接库名及直接验证时间戳/逻辑删除字段 */
    @Autowired JdbcTemplate jdbc;

    /**
     * 安全门禁：校验当前连接的是专用的测试 Schema，防止误连生产或开发共享库。
     */
    @BeforeEach void requireIsolatedDatabase() {
        String database = jdbc.queryForObject("SELECT DATABASE()", String.class);
        assertThat(database).as("Use a dedicated MySQL schema named xiaohongshu_mapper_test_*")
                .matches("xiaohongshu_mapper_test_[a-zA-Z0-9_]+");
    }

    /**
     * 生成唯一小红书号与随机手机号并插入测试用户。
     *
     * @return 已插入并回填主键的 {@link UserDO} 实例
     */
    private UserDO insertUser() {
        UserDO user = new UserDO();
        // 使用随机唯一值避免并发或事务外残留数据触发唯一索引冲突
        user.setXiaohongshuId(UUID.randomUUID().toString().replace("-", "").substring(0, 15));
        user.setPhone("1" + String.format(java.util.Locale.ROOT, "%010d", ThreadLocalRandom.current().nextLong(10_000_000_000L)));
        user.setNickname("测试用户");
        user.setPassword("test-hash");
        assertThat(mapper.insertSelective(user)).isEqualTo(1);
        assertThat(user.getId()).isNotNull();
        return user;
    }

    /**
     * 测试 MySQL 默认值及时间戳映射的准确性。
     * <p>预期结果：状态/性别/删除标记均为默认初始值，创建和更新时间落在数据库执行前后的时间窗口内。</p>
     */
    @Test void insertUsesMySqlDefaultsAndMapsTimestamps() {
        LocalDateTime before = jdbc.queryForObject("SELECT CURRENT_TIMESTAMP", LocalDateTime.class);
        UserDO saved = mapper.selectByPrimaryKey(insertUser().getId());
        LocalDateTime after = jdbc.queryForObject("SELECT CURRENT_TIMESTAMP", LocalDateTime.class);
        assertThat(saved.getStatus()).isZero();
        assertThat(saved.getSex()).isZero();
        assertThat(saved.getIsDeleted()).isFalse();
        assertThat(saved.getCreateTime()).isBetween(before, after);
        assertThat(saved.getUpdateTime()).isBetween(before, after);
        assertThat(saved.getBirthday()).isNull();
    }

    /**
     * 测试在真实 MySQL 下的局部更新与删除行为。
     */
    @Test void selectiveUpdateAndDeleteInMySql() {
        UserDO user = insertUser();
        UserDO update = new UserDO();
        update.setId(user.getId());
        update.setNickname("更新昵称");
        update.setBirthday(LocalDate.of(2000, 2, 3));
        assertThat(mapper.updateByPrimaryKeySelective(update)).isEqualTo(1);

        UserDO saved = mapper.selectByPrimaryKey(user.getId());
        assertThat(saved.getNickname()).isEqualTo("更新昵称");
        assertThat(saved.getBirthday()).isEqualTo(LocalDate.of(2000, 2, 3));
        assertThat(saved.getPassword()).isEqualTo("test-hash");

        assertThat(mapper.deleteByPrimaryKey(user.getId())).isEqualTo(1);
        assertThat(mapper.selectByPrimaryKey(user.getId())).isNull();
    }
}
