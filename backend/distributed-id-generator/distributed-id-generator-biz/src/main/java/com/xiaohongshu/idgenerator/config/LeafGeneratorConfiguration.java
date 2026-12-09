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

@Configuration(proxyBeanMethods = false)
public class LeafGeneratorConfiguration {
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

    @Bean("snowflakeIdGenerator")
    @ConditionalOnProperty(prefix = "leaf.snowflake", name = "enable", havingValue = "true")
    public IDGen snowflakeIdGenerator(@Value("${leaf.snowflake.zk.address}") String zkAddress,
                                      @Value("${leaf.snowflake.port:${server.port:8089}}") int port) {
        return new SnowflakeIDGenImpl(zkAddress, port);
    }
}
