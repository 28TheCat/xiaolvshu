package com.xiaohongshu.idgenerator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 分布式 ID 生成服务启动类。
 */
@SpringBootApplication
public class DistributedIdGeneratorApplication {
    /**
     * 应用入口方法。
     *
     * @param args 命令行启动参数
     */
    public static void main(String[] args) {
        SpringApplication.run(DistributedIdGeneratorApplication.class, args);
    }
}
