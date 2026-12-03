package com.xiaohongshu.common;

/** Backward-compatible JSON utility facade. */
public final class JsonUtils {
    private JsonUtils() {
    }

    public static String toJson(Object value) {
        return com.xiaohongshu.common.util.JsonUtils.toJsonString(value);
    }

    public static <T> T fromJson(String json, Class<T> valueType) {
        return com.xiaohongshu.common.util.JsonUtils.fromJsonString(json, valueType);
    }
}
