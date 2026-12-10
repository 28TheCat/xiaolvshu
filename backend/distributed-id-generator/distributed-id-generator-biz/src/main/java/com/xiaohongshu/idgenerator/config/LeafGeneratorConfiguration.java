package com.xiaohongshu.idgenerator.config;

import com.sankuai.inf.leaf.IDGen;
import com.sankuai.inf.leaf.segment.SegmentIDGenImpl;
import com.sankuai.inf.leaf.segment.dao.IDAllocDao;
import com.sankuai.inf.leaf.segment.dao.impl.IDAllocDaoImpl;
import com.sankuai.inf.leaf.snowflake.SnowflakeIDGenImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * 美团 Leaf 分布式 ID 生成器配置类。
 * <p>根据配置条件按需装配号段模式（Segment）和雪花算法（Snowflake）生成器 Bean。</p>
 */
@Configuration(proxyBeanMethods = false)
public class LeafGeneratorConfiguration {
    /**
     * 注册号段模式 ID 生成器。
     * <p>仅在 {@code leaf.segment.enable=true} 时启用，依赖数据库中的 {@code leaf_alloc} 表。</p>
     *
     * @param dataSource 数据源
     * @return 号段模式 {@link IDGen} 实例
     * @throws IllegalStateException 初始化失败时抛出
     */
    @Bean("segmentIdGenerator")
    @ConditionalOnProperty(prefix = "leaf.segment", name = "enable", havingValue = "true")
    public IDGen segmentIdGenerator(DataSource dataSource) {
        IDAllocDao dao = new IDAllocDaoImpl(dataSource);
        SegmentIDGenImpl generator = new SegmentIDGenImpl();
        generator.setDao(dao);
        if (!generator.init()) {
            throw new IllegalStateException("Leaf segment 模式初始化失败，请确认 leaf_alloc 表和数据库配置");
        }
        return generator;
    }

    /**
     * 注册雪花算法 ID 生成器。
     * <p>仅在 {@code leaf.snowflake.enable=true} 时启用，依赖 ZooKeeper 注册 workerId。</p>
     *
     * @param zkAddress ZooKeeper 连接地址
     * @param port      当前服务端口，用于区分同机多实例
     * @return 雪花算法 {@link IDGen} 实例
     */
    @Bean("snowflakeIdGenerator")
    @ConditionalOnProperty(prefix = "leaf.snowflake", name = "enable", havingValue = "true")
    public IDGen snowflakeIdGenerator(@Value("${leaf.snowflake.zk.address}") String zkAddress,
                                      @Value("${leaf.snowflake.port:${server.port:8089}}") int port) {
        return new SnowflakeIDGenImpl(zkAddress, port);
    }
}
