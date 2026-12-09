package com.xiaohongshu.user.registration.impl;

import com.xiaohongshu.user.rpc.DistributedIdGeneratorRpcService;
import org.springframework.stereotype.Service;
import com.xiaohongshu.user.registration.XiaohongshuIdGenerator;
import com.xiaohongshu.user.rpc.DistributedIdGeneratorRpcService;

/**
 * 小红书号分布式 ID 生成器。
 * <p>
 * 通过 Leaf Snowflake 服务获取全局唯一 ID。
 */
@Service
public class XiaohongshuIdGeneratorImpl implements XiaohongshuIdGenerator {
    private static final String BUSINESS_KEY = "xiaohongshu-user";
    private final DistributedIdGeneratorRpcService distributedIdGeneratorRpcService;

    public XiaohongshuIdGeneratorImpl(DistributedIdGeneratorRpcService distributedIdGeneratorRpcService) {
        this.distributedIdGeneratorRpcService = distributedIdGeneratorRpcService;
    }

    /**
     * 获取 Leaf Snowflake ID，并验证服务响应是正整数。
     */
    @Override
    public String nextId() {
        final String id;
        try {
            id = distributedIdGeneratorRpcService.getSnowflakeId(BUSINESS_KEY);
        } catch (IllegalStateException ex) {
            throw unavailable("Distributed ID service request failed", ex);
        }
        if (id == null || !id.matches("[1-9][0-9]{0,18}")) {
            throw unavailable("Distributed ID service returned an invalid ID", null);
        }
        return id;
    }

    private static IllegalStateException unavailable(String message, Throwable cause) {
        return new IllegalStateException(message, cause);
    }
}
