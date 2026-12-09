package com.xiaohongshu.note.autoconfigure;

import com.xiaohongshu.note.api.NoteClient;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** 为引入 note-api 的服务自动注册笔记 Feign 客户端。 */
@AutoConfiguration
@ConditionalOnMissingBean(NoteClient.class)
@EnableFeignClients(clients = NoteClient.class)
public class NoteFeignAutoConfiguration {}
