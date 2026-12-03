package com.xiaohongshu.operationlog;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.xiaohongshu.operationlog.aspect.OperationLog;
import com.xiaohongshu.operationlog.aspect.OperationLogAspect;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 操作日志自动配置与切面拦截集成测试，验证正常返回、不可序列化结果及业务异常场景的日志记录行为。
 */
class OperationLogIntegrationTest {
    /**
     * 测试自动装配 {@link OperationLogAspect} 后的切面日志记录与结果/异常透传能力。
     * 预期结果：容器正确加载切面 Bean；正常调用输出 INFO 日志及 JSON 结果，不可序列化对象降级提示序列化失败，异常调用输出 WARN 日志并原样抛出异常。
     */
    @Test
    void autoConfiguresAspectAndPreservesResultsAndExceptions() {
        // 挂载 Logback 内存 Appender 以捕获切面实际输出的日志事件
        Logger logger = (Logger) LoggerFactory.getLogger(OperationLogAspect.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            new ApplicationContextRunner().withUserConfiguration(TestConfiguration.class)
                    .run(context -> {
                        assertThat(context).hasSingleBean(OperationLogAspect.class);
                        TestService service = context.getBean(TestService.class);
                        // 验证正常返回、循环引用对象及异常抛出的行为与日志记录
                        assertThat(service.success()).containsKey("time");
                        assertThat(service.unserializable()).isNotNull();
                        assertThatThrownBy(service::failure)
                                .isInstanceOf(IllegalStateException.class)
                                .hasMessage("business failure");
                        assertThat(appender.list).hasSize(3);
                        assertThat(appender.list.get(0).getFormattedMessage())
                                .contains("operation=success", "result={\"time\":\"2026-11-28 12:30:00\"}");
                        assertThat(appender.list.get(1).getFormattedMessage())
                                .contains("serialization failed");
                        assertThat(appender.list.get(2).getLevel()).isEqualTo(Level.WARN);
                        assertThat(appender.list.get(2).getFormattedMessage())
                                .contains("exception=IllegalStateException");
                    });
        } finally {
            // 测试结束后卸载并停止内存 Appender，避免污染其他测试日志输出
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    /**
     * 集成测试专用配置类，启用自动配置并注册测试服务 Bean。
     */
    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class TestConfiguration {
        /**
         * 注册用于触发操作日志切面的测试服务 Bean。
         *
         * @return 测试服务实例
         */
        @Bean
        TestService testService() {
            return new TestService();
        }
    }

    /**
     * 模拟业务服务类，分别覆盖正常返回、不可序列化对象返回与异常抛出三种场景。
     */
    static class TestService {
        /**
         * 模拟正常业务调用并包含日期时间字段。
         *
         * @return 包含测试时间的键值映射
         */
        @OperationLog("success")
        public Map<String, LocalDateTime> success() {
            return Map.of("time", LocalDateTime.of(2026, 11, 28, 12, 30));
        }

        /**
         * 模拟返回存在自引用、无法被 Jackson 序列化的对象。
         *
         * @return 自引用测试对象
         */
        @OperationLog("unserializable")
        public Object unserializable() {
            return new Object() {
                /**
                 * 返回当前对象自身以构造循环引用。
                 *
                 * @return 当前对象实例
                 */
                public Object getSelf() {
                    return this;
                }
            };
        }

        /**
         * 模拟业务方法执行过程中抛出未捕获异常。
         */
        @OperationLog("failure")
        public void failure() {
            throw new IllegalStateException("business failure");
        }
    }
}
