package com.xiaohongshu.common;

import java.util.Map;

/** Backward-compatible JSON utility facade. */
public final class JsonUtils {
    private JsonUtils() {
    }

    public static String toJson(Object value) {
        return com.xiaohongshu.common.util.JsonUtils.toJsonString(value);
    }

    /**
     * 将 JSON 字符串转换为对象。
     *
     * @param json JSON 字符串
     * @param valueType 目标对象类型
     * @param <T> 目标对象类型
     * @return 转换后的对象
     */
    public static <T> T fromJson(String json, Class<T> valueType) {
        return com.xiaohongshu.common.util.JsonUtils.fromJsonString(json, valueType);
    }

    /** 将 JSON 对象字符串转换为 Map。 */
    public static Map<String, Object> fromJsonToMap(String json) {
        return com.xiaohongshu.common.util.JsonUtils.fromJsonStringToMap(json);
    }
}
