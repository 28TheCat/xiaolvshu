package com.xiaohongshu.userrelation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import com.xiaohongshu.user.api.UserFeignApi;

/** User relation microservice entry point. */
@SpringBootApplication
@EnableFeignClients(clients = UserFeignApi.class)
public class UserRelationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserRelationServiceApplication.class, args);
    }
}
