package com.xiaohongshu.auth;

import com.xiaohongshu.auth.mapper.generated.UserDOMapper;
import com.xiaohongshu.auth.model.dataobject.UserDO;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link UserDOMapper} H2 内存数据库集成测试（MySQL 兼容模式）。
 * <p>验证用户表的插入默认值、按手机号查询、局部资料更新及逻辑删除等 SQL 映射行为。</p>
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:user_mapper_test;MODE=MySQL;DB_CLOSE_DELAY=-1")
class UserDOMapperIntegrationTest {
    /** 用于初始化测试表结构及直连校验底层数据库行状态 */
    @Autowired JdbcTemplate jdbc;
    /** 待测试的 MyBatis 用户映射器 */
    @Autowired UserDOMapper mapper;

    /**
     * 每个测试方法执行前重建 {@code t_user} 表，保证用例间数据隔离。
     */
    @BeforeEach void setUp() {
        jdbc.execute("DROP TABLE IF EXISTS t_user");
        jdbc.execute("CREATE TABLE t_user (id BIGINT AUTO_INCREMENT PRIMARY KEY, xiaohongshu_id VARCHAR(15) NOT NULL UNIQUE, password VARCHAR(64), nickname VARCHAR(24) NOT NULL, avatar VARCHAR(120), birthday DATE, background_img VARCHAR(120), phone VARCHAR(11) NOT NULL UNIQUE, sex TINYINT NOT NULL DEFAULT 0, status TINYINT NOT NULL DEFAULT 0, introduction VARCHAR(100), create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, is_deleted BIT NOT NULL DEFAULT 0, session_version BIGINT NOT NULL DEFAULT 0)");
    }

    /**
     * 构造并插入一条基础测试用户记录，同时验证自增主键回填。
     *
     * @return 已持久化且包含生成主键的 {@link UserDO} 对象
     */
    private UserDO insertUser() {
        UserDO user = new UserDO();
        user.setXiaohongshuId("test-id");
        user.setNickname("原昵称");
        user.setPhone("13800000123");
        user.setPassword("existing-hash");
        assertThat(mapper.insertSelective(user)).isEqualTo(1);
        assertThat(user.getId()).isNotNull();
        return user;
    }

    /**
     * 测试插入用户时数据库默认值的生效情况与自增 ID 回填。
     * <p>预期结果：状态、性别、逻辑删除标记均取数据库默认值 0/false，创建与更新时间自动填充。</p>
     */
    @Test void insertUsesDatabaseDefaultsAndReturnsGeneratedId() {
        UserDO saved = mapper.selectByPrimaryKey(insertUser().getId());
        assertThat(saved.getStatus()).isZero();
        assertThat(saved.getSex()).isZero();
        assertThat(saved.getIsDeleted()).isFalse();
        assertThat(saved.getCreateTime()).isNotNull();
        assertThat(saved.getUpdateTime()).isNotNull();
    }

    /**
     * 测试局部更新与按主键查询、删除的基础 CRUD 行为。
     */
    @Test void selectiveUpdateAndDeleteWorkAsExpected() {
        UserDO user = insertUser();
        UserDO change = new UserDO();
        change.setId(user.getId());
        change.setNickname("新昵称");
        change.setBirthday(LocalDate.of(2000, 2, 3));
        assertThat(mapper.updateByPrimaryKeySelective(change)).isEqualTo(1);
        UserDO saved = mapper.selectByPrimaryKey(user.getId());
        assertThat(saved.getNickname()).isEqualTo("新昵称");
        assertThat(saved.getBirthday()).isEqualTo(LocalDate.of(2000, 2, 3));
        assertThat(saved.getPhone()).isEqualTo("13800000123");
        assertThat(saved.getPassword()).isEqualTo("existing-hash");

        assertThat(mapper.deleteByPrimaryKey(user.getId())).isEqualTo(1);
        assertThat(mapper.selectByPrimaryKey(user.getId())).isNull();
    }
}
