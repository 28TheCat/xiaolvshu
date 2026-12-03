package com.xiaohongshu.user;

import com.xiaohongshu.common.validator.ParamValidator;
import java.net.URI;
import java.util.regex.Pattern;

public final class UserProfileValidator {
    private static final Pattern NICKNAME = Pattern.compile("(?:\\p{L}\\p{M}*|\\p{Nd}|[_-])+");
    private static final Pattern MEDIA_PATH = Pattern.compile("/api/media/[A-Za-z0-9_-]+");

    private UserProfileValidator() {
    }

    public static void validateText(String nickname, String introduction) {
        if (nickname != null) {
            int length = nickname.codePointCount(0, nickname.length());
            ParamValidator.require(length >= 2 && length <= 24, "昵称长度必须为2-24个字符");
            ParamValidator.require(NICKNAME.matcher(nickname).matches(), "昵称只能包含字母（含中文）、数字、下划线和连字符");
        }
        ParamValidator.requireMaxLength(introduction, 100, "个人简介");
    }

    public static void validateImageUrl(String value, String fieldName) {
        if (value == null || value.isEmpty()) {
            return;
        }
        ParamValidator.requireMaxLength(value, 120, fieldName + "地址");
        ParamValidator.require(MEDIA_PATH.matcher(value).matches() || isHttpUrl(value), fieldName + "地址格式不正确");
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
