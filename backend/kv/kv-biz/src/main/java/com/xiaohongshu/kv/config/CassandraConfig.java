package com.xiaohongshu.kv.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.cassandra.repository.config.EnableCassandraRepositories;

/** Cassandra repository configuration for the key-value service. */
@Configuration(proxyBeanMethods = false)
@EnableCassandraRepositories(basePackages = "com.xiaohongshu.kv.domain.repository")
public class CassandraConfig {
}
