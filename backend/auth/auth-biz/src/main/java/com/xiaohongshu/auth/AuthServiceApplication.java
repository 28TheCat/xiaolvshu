package com.xiaohongshu.auth;

import com.xiaohongshu.user.api.client.UserLoginClient;
import com.xiaohongshu.user.api.client.UserPasswordClient;
import com.xiaohongshu.user.api.client.UserRegistrationClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.mybatis.spring.annotation.MapperScan;

/**
 * 认证服务 Spring Boot 应用启动入口类。
 */
@SpringBootApplication
@EnableFeignClients(clients = {UserLoginClient.class, UserPasswordClient.class, UserRegistrationClient.class})
@MapperScan("com.xiaohongshu.auth.mapper.generated")
public class AuthServiceApplication {
    /**
     * 应用程序主入口，引导启动认证服务上下文。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
