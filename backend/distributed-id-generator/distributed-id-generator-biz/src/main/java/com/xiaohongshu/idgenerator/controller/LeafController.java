package com.xiaohongshu.idgenerator.controller;

import com.sankuai.inf.leaf.IDGen;
import com.sankuai.inf.leaf.common.Result;
import com.sankuai.inf.leaf.common.Status;
import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class LeafController implements DistributedIdGeneratorClient {
    private final ObjectProvider<IDGen> segmentGenerator;
    private final ObjectProvider<IDGen> snowflakeGenerator;

    public LeafController(@Qualifier("segmentIdGenerator") ObjectProvider<IDGen> segmentGenerator,
                          @Qualifier("snowflakeIdGenerator") ObjectProvider<IDGen> snowflakeGenerator) {
        this.segmentGenerator = segmentGenerator;
        this.snowflakeGenerator = snowflakeGenerator;
    }

    @Override
    @GetMapping("/segment/get/{key}")
    public String getSegmentId(@PathVariable("key") String key) {
        return generate(segmentGenerator.getIfAvailable(), key, "Leaf 号段模式未启用");
    }

    @Override
    @GetMapping("/snowflake/get/{key}")
    public String getSnowflakeId(@PathVariable("key") String key) {
        return generate(snowflakeGenerator.getIfAvailable(), key, "Leaf 雪花模式未启用");
    }

    private String generate(IDGen generator, String key, String disabledMessage) {
        if (key == null || key.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "业务标识 key 不能为空");
        }
        if (generator == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, disabledMessage);
        }
        Result result = generator.get(key);
        if (result == null || result.getStatus() != Status.SUCCESS) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Leaf ID 生成失败");
        }
        return String.valueOf(result.getId());
    }
}
