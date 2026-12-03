package com.xiaohongshu.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 网关服务启动类，负责引导 Spring Cloud Gateway MVC 应用上下文初始化。
 */
@SpringBootApplication
public class GatewayApplication {
    /**
     * 应用程序主入口。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) { SpringApplication.run(GatewayApplication.class, args); }
}
