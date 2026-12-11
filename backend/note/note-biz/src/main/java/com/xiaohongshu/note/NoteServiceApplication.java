package com.xiaohongshu.note;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;
import com.xiaohongshu.common.notification.NotificationOutboxPublisher;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.mybatis.spring.annotation.MapperScan;
import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.api.client.UserLoginClient;
import com.xiaohongshu.count.api.CountFeignApi;
import com.xiaohongshu.note.feed.FollowingRelationClient;

/** 笔记微服务启动入口及基础设施客户端配置。 */
@SpringBootApplication
@Import({NotificationOutboxWriter.class, NotificationOutboxPublisher.class})
@ConfigurationPropertiesScan
@MapperScan("com.xiaohongshu.note.mapper")
@EnableFeignClients(clients = {KeyValueFeignApi.class, DistributedIdGeneratorClient.class,
        UserFeignApi.class, UserLoginClient.class, CountFeignApi.class, FollowingRelationClient.class})
public class NoteServiceApplication {
    /** 启动 Spring Boot 笔记服务。 */
    public static void main(String[] args) {
        SpringApplication.run(NoteServiceApplication.class, args);
    }
}
