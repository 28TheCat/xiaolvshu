package com.xiaohongshu.idgenerator.api;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** RPC contract for the Leaf ID generation service. */
@FeignClient(name = "distributed-id-generator", contextId = "distributedIdGeneratorClient",
        url = "${id-generator.url:}")
public interface DistributedIdGeneratorClient {
    @GetMapping("/api/segment/get/{key}")
    String getSegmentId(@PathVariable("key") String key);

    @GetMapping("/api/snowflake/get/{key}")
    String getSnowflakeId(@PathVariable("key") String key);
}
