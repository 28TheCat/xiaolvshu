package com.xiaohongshu.common.validator;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhoneNumberValidatorTest {
    private static class Request {
        @NotBlank(message = "手机号不能为空")
        @PhoneNumber
        String phone;

        Request(String phone) {
            this.phone = phone;
        }
    }

    @Test
    void validatesPhoneFormatAndLeavesNullToNotBlank() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            Validator validator = factory.getValidator();
            assertTrue(validator.validate(new Request("13812345678")).isEmpty());
            assertEquals("手机号格式不正确，需为以 1 开头的 11 位数字", validator.validate(new Request("23812345678")).iterator().next().getMessage());
            assertEquals("手机号格式不正确，需为以 1 开头的 11 位数字", validator.validate(new Request("1381234567")).iterator().next().getMessage());
            assertEquals("手机号格式不正确，需为以 1 开头的 11 位数字", validator.validate(new Request("1381234567a")).iterator().next().getMessage());
            assertEquals("手机号不能为空", validator.validate(new Request(null)).iterator().next().getMessage());
        }
    }
}
