package com.xiaohongshu.comment;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 评论服务应用集成测试类，用于验证 Spring Boot 上下文能否正常装配与启动。
 */
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.config.import-check.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:comment_test",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class CommentServiceApplicationTest {

    /**
     * 测试应用上下文加载：预期 Spring 容器顺利完成初始化且不抛出任何异常。
     */
    @Test
    void contextLoads() {
    }
}
