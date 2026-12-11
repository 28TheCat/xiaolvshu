package com.xiaohongshu.comment.autoconfigure;

import com.xiaohongshu.comment.api.CommentClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** 评论服务 Feign 客户端自动配置类。 */
@AutoConfiguration
@ConditionalOnMissingBean(CommentClient.class)
@EnableFeignClients(clients = CommentClient.class)
public class CommentFeignAutoConfiguration {}
