package com.xiaohongshu.storage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 对象存储微服务的 Spring Boot 启动入口。 */
@SpringBootApplication
public class ObjectStorageApplication {
    /** 启动对象存储服务。 */
    public static void main(String[] args) {
        SpringApplication.run(ObjectStorageApplication.class, args);
    }
}
