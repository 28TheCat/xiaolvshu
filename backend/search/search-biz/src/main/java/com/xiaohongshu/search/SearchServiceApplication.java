package com.xiaohongshu.search;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.openfeign.EnableFeignClients;
import com.xiaohongshu.kv.api.KeyValueFeignApi;

/** Search service application entry point. */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableFeignClients(clients = KeyValueFeignApi.class)
public class SearchServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SearchServiceApplication.class, args);
    }
}
