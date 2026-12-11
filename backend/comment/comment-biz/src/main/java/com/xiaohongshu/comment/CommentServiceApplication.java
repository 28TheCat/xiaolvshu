package com.xiaohongshu.comment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import com.xiaohongshu.common.notification.NotificationOutboxWriter;
import com.xiaohongshu.common.notification.NotificationOutboxPublisher;
import org.springframework.cloud.openfeign.EnableFeignClients;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import com.xiaohongshu.note.api.NoteClient;

/**
 * 评论服务启动类，负责引导并启动评论微服务 Spring Boot 应用上下文。
 */
@SpringBootApplication
@Import({NotificationOutboxWriter.class, NotificationOutboxPublisher.class})
@EnableFeignClients(clients = {KeyValueFeignApi.class, UserFeignApi.class, DistributedIdGeneratorClient.class,
        NoteClient.class})
public class CommentServiceApplication {

    /**
     * 评论服务主入口方法。
     *
     * @param args 启动命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(CommentServiceApplication.class, args);
    }
}
