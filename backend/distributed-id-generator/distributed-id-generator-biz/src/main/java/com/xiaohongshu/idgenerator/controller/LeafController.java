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

/**
 * 分布式 ID 生成器 HTTP 控制器。
 * <p>实现 {@link DistributedIdGeneratorClient} 契约，对外提供号段模式与雪花模式 ID 获取接口。</p>
 */
@RestController
@RequestMapping("/api")
public class LeafController implements DistributedIdGeneratorClient {
    private final ObjectProvider<IDGen> segmentGenerator;
    private final ObjectProvider<IDGen> snowflakeGenerator;

    /**
     * 构造方法，使用 {@link ObjectProvider} 延迟按需获取生成器实例（未启用时为 null）。
     *
     * @param segmentGenerator   号段模式生成器提供者
     * @param snowflakeGenerator 雪花模式生成器提供者
     */
    public LeafController(@Qualifier("segmentIdGenerator") ObjectProvider<IDGen> segmentGenerator,
                          @Qualifier("snowflakeIdGenerator") ObjectProvider<IDGen> snowflakeGenerator) {
        this.segmentGenerator = segmentGenerator;
        this.snowflakeGenerator = snowflakeGenerator;
    }

    /**
     * 获取号段模式分布式 ID。
     *
     * @param key 业务标识 key
     * @return 生成的 ID 字符串
     */
    @Override
    @GetMapping("/segment/get/{key}")
    public String getSegmentId(@PathVariable("key") String key) {
        return generate(segmentGenerator.getIfAvailable(), key, "Leaf 号段模式未启用");
    }

    /**
     * 获取雪花算法分布式 ID。
     *
     * @param key 业务标识 key
     * @return 生成的 ID 字符串
     */
    @Override
    @GetMapping("/snowflake/get/{key}")
    public String getSnowflakeId(@PathVariable("key") String key) {
        return generate(snowflakeGenerator.getIfAvailable(), key, "Leaf 雪花模式未启用");
    }

    /**
     * 统一校验参数并调用对应的 Leaf 生成器生成 ID。
     *
     * @param generator       ID 生成器实例，未启用时为 {@code null}
     * @param key             业务标识 key
     * @param disabledMessage 生成器未启用时的提示信息
     * @return 生成的 ID 字符串
     */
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
