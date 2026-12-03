package com.xiaohongshu.common.validator;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;

public final class ParamValidator {
    private ParamValidator() {
    }

    public static void require(boolean valid, String message) {
        if (!valid) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, message);
        }
    }

    public static <T> T requireNotNull(T value, String message) {
        require(value != null, message);
        return value;
    }

    public static String requireNotBlank(String value, String message) {
        require(value != null && !value.isBlank(), message);
        return value;
    }

    /** 可选字段沿用 Bean Validation 的 UTF-16 长度。 */
    public static void requireMaxLength(String value, int max, String fieldName) {
        require(value == null || value.length() <= max, fieldName + "不能超过" + max + "个字符");
    }
}
