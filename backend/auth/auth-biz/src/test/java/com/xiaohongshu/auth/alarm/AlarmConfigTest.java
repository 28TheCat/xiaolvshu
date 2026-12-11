package com.xiaohongshu.auth.alarm;

import com.xiaohongshu.auth.alarm.AlarmInterface;
import com.xiaohongshu.auth.alarm.impl.MailAlarmHelper;
import com.xiaohongshu.auth.alarm.impl.SmsAlarmHelper;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.context.scope.refresh.RefreshScope;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.test.util.AopTestUtils;
import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link AlarmConfig} 告警配置单元测试。
 * <p>
 * 验证告警实现类在配置动态刷新（{@code RefreshScope}）时的热切换行为以及未知告警类型的校验逻辑。
 * </p>
 */
class AlarmConfigTest {
    /**
     * 测试当配置 {@code alarm.type} 发生变化并触发 {@link RefreshScope#refreshAll()} 时，
     * 容器中的 {@link AlarmInterface} 代理 Bean 是否会动态切换为对应的新实现类。
     * <p>
     * 预期结果：初始为 {@link MailAlarmHelper}，修改配置并刷新后切换为 {@link SmsAlarmHelper}。
     * </p>
     *
     * @throws Exception 上下文刷新或测试执行异常
     */
    @Test
    void refreshReplacesImplementationWhenTypeChanges() throws Exception {
        // 准备初始配置：指定告警类型为邮件（mail）
        Map<String, Object> properties = new HashMap<>();
        properties.put("alarm.type", "mail");
        try (var context = new AnnotationConfigApplicationContext()) {
            // 将动态属性源注入 Spring 上下文，并注册 RefreshScope 与待测配置类
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", properties));
            context.register(RefreshScope.class, AlarmConfig.class);
            context.refresh();

            // 验证刷新前代理对象底层实际类型为 MailAlarmHelper
            AlarmInterface alarm = context.getBean(AlarmInterface.class);
            assertInstanceOf(MailAlarmHelper.class, AopTestUtils.getTargetObject(alarm));
            assertEquals("mail", alarm.getAlarmType());

            // 模拟配置中心修改 alarm.type 为 sms 并触发全局 RefreshScope 刷新
            properties.put("alarm.type", "sms");
            context.getBean(RefreshScope.class).refreshAll();

            // 验证同一个代理引用在刷新后已切换为 SmsAlarmHelper
            assertInstanceOf(SmsAlarmHelper.class, AopTestUtils.getTargetObject(alarm));
            assertEquals("sms", alarm.getAlarmType());
        }
    }

    /**
     * 测试传入不支持的告警类型时，工厂方法是否快速失败并抛出异常。
     * <p>
     * 预期结果：抛出 {@link IllegalArgumentException}。
     * </p>
     */
    @Test
    void rejectsUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> new AlarmConfig().alarmHelper("unknown"));
    }
}
