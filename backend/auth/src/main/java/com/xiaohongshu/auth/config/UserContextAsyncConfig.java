package com.xiaohongshu.auth.config;

import com.alibaba.ttl.TtlRunnable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration(proxyBeanMethods = false)
@EnableAsync
public class UserContextAsyncConfig {
    @Bean
    TaskDecorator userContextTaskDecorator() {
        return task -> TtlRunnable.get(task, true, true);
    }
}
