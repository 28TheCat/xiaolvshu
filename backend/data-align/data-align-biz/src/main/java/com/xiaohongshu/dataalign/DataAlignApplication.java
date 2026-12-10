package com.xiaohongshu.dataalign;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;

/** Spring Boot entry point for the data alignment service. */
@SpringBootApplication
@MapperScan("com.xiaohongshu.dataalign.domain.mapper")
public class DataAlignApplication {

    public static void main(String[] args) {
        SpringApplication.run(DataAlignApplication.class, args);
    }
}
