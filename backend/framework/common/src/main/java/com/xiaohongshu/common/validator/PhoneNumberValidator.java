package com.xiaohongshu.common.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import cn.hutool.core.util.PhoneUtil;

/**
 * {@link PhoneNumber} 注解对应的手机号校验器
 * <p>
 * 校验输入字符串是否为中国大陆手机号；若值为 {@code null} 则直接放行（非空校验由 {@code @NotNull}/{@code @NotBlank} 负责）。
 */
public class PhoneNumberValidator implements ConstraintValidator<PhoneNumber, String> {
    /**
     * 执行手机号格式校验
     *
     * @param phoneNumber 待校验的手机号字符串
     * @param context     Jakarta 校验上下文
     * @return 为 {@code null} 或匹配正则时返回 {@code true}，否则返回 {@code false}
     */
    @Override
    public boolean isValid(String phoneNumber, ConstraintValidatorContext context) {
        // 允许为 null，避免与 @NotBlank/@NotNull 职责耦合
        return phoneNumber == null || PhoneUtil.isMobile(phoneNumber);
    }
}
