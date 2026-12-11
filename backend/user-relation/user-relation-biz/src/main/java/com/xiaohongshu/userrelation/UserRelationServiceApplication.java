package com.xiaohongshu.userrelation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;
import com.xiaohongshu.common.notification.NotificationOutboxPublisher;
import org.springframework.cloud.openfeign.EnableFeignClients;
import com.xiaohongshu.user.api.UserFeignApi;

/** User relation microservice entry point. */
@SpringBootApplication
@Import({NotificationOutboxWriter.class, NotificationOutboxPublisher.class})
@EnableFeignClients(clients = UserFeignApi.class)
public class UserRelationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserRelationServiceApplication.class, args);
    }
}
