package com.xiaohongshu.kv;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Key-value service application entry point. */
@SpringBootApplication
public class KvServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(KvServiceApplication.class, args);
    }
}
