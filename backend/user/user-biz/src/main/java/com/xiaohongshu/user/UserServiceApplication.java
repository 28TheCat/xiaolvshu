package com.xiaohongshu.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import com.xiaohongshu.storage.api.FileFeignApi;
import com.xiaohongshu.user.api.UserFeignApi;

@SpringBootApplication
@EnableFeignClients(clients = {FileFeignApi.class, DistributedIdGeneratorClient.class, UserFeignApi.class})
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
