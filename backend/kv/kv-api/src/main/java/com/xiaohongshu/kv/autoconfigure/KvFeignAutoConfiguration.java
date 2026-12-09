package com.xiaohongshu.kv.autoconfigure;

import com.xiaohongshu.kv.api.KeyValueFeignApi;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.cloud.openfeign.EnableFeignClients;

@AutoConfiguration
@ConditionalOnMissingBean(KeyValueFeignApi.class)
@EnableFeignClients(clients = KeyValueFeignApi.class)
public class KvFeignAutoConfiguration {
}
