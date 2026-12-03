package com.xiaohongshu.auth;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import cn.dev33.satoken.stp.StpUtil;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sa-Token Redis 会话持久化集成测试。
 * <p>验证认证服务在 Spring 应用上下文重启后，已签发的登录态依然能从 Redis 恢复并保持有效。</p>
 */
class SaTokenRedisRestartTest {
    /**
     * 测试应用重启后登录会话的持久性。
     * <p>预期结果：首次启动创建会话并写入 Redis 后，重启第二个应用上下文仍能通过原 Token 解析出相同的登录 ID。</p>
     */
    @Test
    void loginSurvivesApplicationContextRestart() {
        String loginId = "restart-test-" + UUID.randomUUID();
        String token;
        // 阶段一：启动首个应用上下文，确认使用 Redis DAO 并创建登录会话
        try (ConfigurableApplicationContext first = startApplication()) {
            assertThat(SaManager.getSaTokenDao()).isInstanceOf(SaTokenDaoForRedisTemplate.class);
            token = StpUtil.getStpLogic().createLoginSession(loginId);
            assertThat(StpUtil.getLoginIdByToken(token)).hasToString(loginId);
        }
        // 阶段二：重启全新应用上下文，验证 Token 状态不依赖进程内存且可从 Redis 正确读取
        try (ConfigurableApplicationContext second = startApplication()) {
            try {
                assertThat(SaManager.getSaTokenDao()).isInstanceOf(SaTokenDaoForRedisTemplate.class);
                assertThat(StpUtil.getLoginIdByToken(token)).hasToString(loginId);
            } finally {
                // 清理测试产生的 Redis 会话数据，避免污染环境
                StpUtil.logoutByTokenValue(token);
            }
        }
    }

    /**
     * 以非 Web 模式启动认证服务 Spring 应用上下文，用于模拟服务重启。
     *
     * @return 已启动的可关闭应用上下文
     */
    private ConfigurableApplicationContext startApplication() {
        return new SpringApplicationBuilder(AuthServiceApplication.class)
                .web(WebApplicationType.NONE)
                .run();
    }
}
