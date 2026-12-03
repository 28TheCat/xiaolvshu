package com.xiaohongshu.operationlog.aspect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 通用操作日志注解，用于标记需要记录操作名称、执行耗时及返回结果的业务方法。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {
    /**
     * 操作名称或业务说明。
     *
     * @return 操作描述信息，默认为空字符串
     */
    String value() default "";
}
