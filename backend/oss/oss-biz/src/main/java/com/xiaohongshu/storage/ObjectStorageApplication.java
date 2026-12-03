package com.xiaohongshu.storage;

import com.xiaohongshu.storage.api.FileFeignApi;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients(basePackageClasses = FileFeignApi.class)
public class ObjectStorageApplication {
    public static void main(String[] args) {
        SpringApplication.run(ObjectStorageApplication.class, args);
    }
}
