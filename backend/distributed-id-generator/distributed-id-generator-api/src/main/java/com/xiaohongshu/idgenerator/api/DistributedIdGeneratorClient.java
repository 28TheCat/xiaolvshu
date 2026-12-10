package com.xiaohongshu.idgenerator.api;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 分布式 ID 生成服务 Feign 客户端接口。
 * <p>提供基于美团 Leaf 的号段（Segment）与雪花（Snowflake）两种 ID 生成方式。</p>
 */
@FeignClient(name = "distributed-id-generator", contextId = "distributedIdGeneratorClient",
        url = "${id-generator.url:}")
public interface DistributedIdGeneratorClient {
    /**
     * 获取号段模式（Segment）分布式 ID。
     *
     * @param key 业务标识 key（对应数据库 leaf_alloc 表中的 biz_tag）
     * @return 生成的分布式 ID 字符串
     */
    @GetMapping("/api/segment/get/{key}")
    String getSegmentId(@PathVariable("key") String key);

    /**
     * 获取雪花算法（Snowflake）分布式 ID。
     *
     * @param key 业务标识 key
     * @return 生成的分布式 ID 字符串
     */
    @GetMapping("/api/snowflake/get/{key}")
    String getSnowflakeId(@PathVariable("key") String key);
}
