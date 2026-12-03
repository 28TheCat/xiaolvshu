package com.xiaohongshu.operationlog.aspect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * API 接口操作日志注解，用于标记需要记录执行耗时与返回值日志的接口方法。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiOperationLog {
    /**
     * API 功能描述
     *
     * @return 操作描述文本，默认为空字符串
     */
    String description() default "";

    /**
     * 默认描述
     *
     * @return 操作描述文本，默认为空字符串
     */
    String value() default "";

    /**
     * 是否将方法返回值序列化并输出到日志中。
     *
     * @return 为 {@code true} 时记录返回值，为 {@code false} 时省略返回值，默认为 {@code true}
     */
    boolean logResult() default true;
}
