package com.xiaohongshu.common.utils;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import java.util.regex.Pattern;

/** 通用请求参数校验工具。 */
public final class ParamUtils {
    private static final Pattern NICKNAME = Pattern.compile("(?:\\p{L}\\p{M}*|\\p{Nd}|[_-])+");
    private static final Pattern USER_ID = Pattern.compile("[A-Za-z0-9_]+");

    private ParamUtils() {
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

    /** 按 Unicode 码点计算可选文本的最大字符数。 */
    public static void requireMaxCodePointLength(String value, int max, String fieldName) {
        require(value == null || value.codePointCount(0, value.length()) <= max,
                fieldName + "不能超过" + max + "个字符");
    }

    /**
     * 校验用户主动设置的昵称。长度按 Unicode 码点计算，允许字母、组合音标、数字、下划线和连字符。
     * null 表示本次没有修改昵称，因此不校验。
     */
    public static void validateNickname(String nickname) {
        if (nickname == null) {
            return;
        }
        int length = nickname.codePointCount(0, nickname.length());
        require(length >= 2 && length <= 24, "昵称长度必须为2-24个字符");
        require(NICKNAME.matcher(nickname).matches(), "昵称只能包含字母（含中文）、数字、下划线和连字符");
    }

    /** 校验小红书号，只允许英文字母、数字和下划线。 */
    public static void validateUserId(String userId) {
        requireNotBlank(userId, "用户ID不能为空");
        require(USER_ID.matcher(userId).matches(), "ID只能包含英文字母、数字和下划线");
    }
}
