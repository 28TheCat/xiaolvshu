package com.xiaohongshu.storage.autoconfigure;

import com.xiaohongshu.storage.api.FileFeignApi;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.openfeign.EnableFeignClients;

/** 为引入 oss-api 的服务自动注册文件 Feign 客户端。 */
@AutoConfiguration
@ConditionalOnMissingBean(FileFeignApi.class)
@EnableFeignClients(clients = FileFeignApi.class)
public class OssFeignAutoConfiguration {
}
