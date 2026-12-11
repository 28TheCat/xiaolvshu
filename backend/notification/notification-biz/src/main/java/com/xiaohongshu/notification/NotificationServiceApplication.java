package com.xiaohongshu.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import com.xiaohongshu.kv.api.KeyValueFeignApi;

@SpringBootApplication
@EnableFeignClients(clients = KeyValueFeignApi.class)
public class NotificationServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
