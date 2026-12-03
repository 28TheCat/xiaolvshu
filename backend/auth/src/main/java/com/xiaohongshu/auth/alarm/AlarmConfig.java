package com.xiaohongshu.auth.alarm;

import com.xiaohongshu.auth.alarm.impl.MailAlarmHelper;
import com.xiaohongshu.auth.alarm.impl.SmsAlarmHelper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 告警服务配置类，根据动态配置项按需装配并刷新具体的告警渠道实现。
 */
@Configuration(proxyBeanMethods = false)
@RefreshScope
public class AlarmConfig {
    /**
     * 创建并注册支持动态刷新的告警助手 Bean。
     *
     * @param alarmType 告警类型配置值（支持 {@code sms} 或 {@code mail}，默认 {@code mail}）
     * @return 对应的 {@link AlarmInterface} 告警实现实例
     * @throws IllegalArgumentException 当配置了不支持的告警类型时抛出
     */
    @Bean
    @RefreshScope
    public AlarmInterface alarmHelper(@Value("${alarm.type:mail}") String alarmType) {
        // 根据 Nacos/配置中心下发的告警类型动态切换告警策略实现
        return switch (alarmType) {
            case "sms" -> new SmsAlarmHelper();
            case "mail" -> new MailAlarmHelper();
            default -> throw new IllegalArgumentException("错误的告警类型: " + alarmType);
        };
    }
}
