package com.xiaohongshu.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskDecorator;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** 认证服务专用线程池配置。 */
@Configuration(proxyBeanMethods = false)
public class ThreadPoolConfig {
    @Bean(name = "smsExecutor", defaultCandidate = false)
    TaskExecutor smsExecutor(TaskDecorator userContextTaskDecorator) {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        // 避免任务长时间排队，短信验证码有效期为 3 分钟
        executor.setQueueCapacity(50);
        executor.setKeepAliveSeconds(30);
        executor.setThreadNamePrefix("auth-sms-");
        executor.setTaskDecorator(userContextTaskDecorator);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        return executor;
    }
}
