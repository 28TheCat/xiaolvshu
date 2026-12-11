package com.xiaohongshu.user.service;

import com.xiaohongshu.common.utils.ParamUtils;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.user.enums.ResponseCodeEnum;
import java.net.URI;
import java.util.regex.Pattern;

public final class UserProfileValidator {
    private static final Pattern MEDIA_PATH = Pattern.compile("/api/media/[A-Za-z0-9_-]+");

    private UserProfileValidator() {
    }

    public static void validateText(String nickname, String introduction) {
        try {
            ParamUtils.validateNickname(nickname);
            ParamUtils.requireMaxCodePointLength(introduction, 100, "个人简介");
        } catch (BizException exception) {
            throw new BizException(ResponseCodeEnum.INVALID_PROFILE, exception.getMessage());
        }
    }

    public static void validateImageUrl(String value, String fieldName) {
        if (value == null || value.isEmpty()) {
            return;
        }
        try {
            ParamUtils.requireMaxLength(value, 120, fieldName + "地址");
            ParamUtils.require(MEDIA_PATH.matcher(value).matches() || isHttpUrl(value), fieldName + "地址格式不正确");
        } catch (BizException exception) {
            throw new BizException(ResponseCodeEnum.INVALID_PROFILE, exception.getMessage());
        }
    }

    private static boolean isHttpUrl(String value) {
        try {
            URI uri = URI.create(value);
            return uri.getHost() != null && uri.getUserInfo() == null
                    && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
