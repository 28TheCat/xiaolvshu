package com.xiaohongshu.userrelation.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/** Registers user relation MyBatis mapper interfaces. */
@Configuration(proxyBeanMethods = false)
@MapperScan("com.xiaohongshu.userrelation.domain.mapper")
public class UserRelationMyBatisConfiguration {
}
