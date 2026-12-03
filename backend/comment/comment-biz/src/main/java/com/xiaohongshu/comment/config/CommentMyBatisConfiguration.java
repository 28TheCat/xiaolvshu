package com.xiaohongshu.comment.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/** Registers MyBatis mapper interfaces for the comment service. */
@Configuration(proxyBeanMethods = false)
@MapperScan("com.xiaohongshu.comment.mapper")
public class CommentMyBatisConfiguration {
}
