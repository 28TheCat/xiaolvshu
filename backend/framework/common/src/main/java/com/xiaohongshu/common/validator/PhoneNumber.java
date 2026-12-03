package com.xiaohongshu.common.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 中国大陆手机号格式校验注解
 * <p>
 * 配合 {@link PhoneNumberValidator} 使用，用于校验方法参数或实体字段是否符合以 1 开头的 11 位数字格式。
 */
@Documented
@Constraint(validatedBy = PhoneNumberValidator.class)
@Target({ElementType.METHOD, ElementType.FIELD, ElementType.ANNOTATION_TYPE, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface PhoneNumber {
    /**
     * 校验失败时的默认提示信息
     *
     * @return 错误提示信息
     */
    String message() default "手机号格式不正确，需为以 1 开头的 11 位数字";

    /**
     * 校验分组
     *
     * @return 分组类型数组
     */
    Class<?>[] groups() default {};

    /**
     * 校验负载信息
     *
     * @return 负载类型数组
     */
    Class<? extends Payload>[] payload() default {};
}
