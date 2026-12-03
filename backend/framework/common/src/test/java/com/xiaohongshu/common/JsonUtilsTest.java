package com.xiaohongshu.common;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link JsonUtils} 工具类单元测试，验证 JSON 序列化、反序列化及异常场景处理。
 */
class JsonUtilsTest {
    /**
     * 测试空值及日期时间类型的序列化结果。
     * 预期结果：null 序列化为 "null"，{@link LocalDateTime} 和 {@link LocalDate} 按指定格式输出。
     */
    @Test
    void serializesValuesAndDates() throws Exception {
        assertEquals("null", JsonUtils.toJson(null));
        assertEquals("\"2026-11-28 12:30:00\"", JsonUtils.toJson(LocalDateTime.of(2026, 11, 28, 12, 30)));
        assertEquals("{\"date\":\"2026-11-28\"}",
                JsonUtils.toJson(Map.of("date", LocalDate.of(2026, 11, 28))));
    }

    /**
     * 测试不可序列化对象触发异常处理。
     * 预期结果：空对象按照项目 Jackson 配置序列化为 {}。
     */
    @Test
    void serializesEmptyBean() {
        assertEquals("{}", JsonUtils.toJson(new Object()));
    }

    /**
     * 测试 util 包下 {@code JsonUtils} 对 Java 时间类型、空对象及 null 的兼容处理。
     * 预期结果：支持 {@link LocalDateTime} 双向转换，空对象序列化为 "{}"，null 返回 "null"。
     */
    @Test
    void serializesJavaTimeAndEmptyBeansWithUtilPackage() {
        assertEquals("\"2026-11-28 12:30:00\"",
                com.xiaohongshu.common.util.JsonUtils.toJsonString(
                        LocalDateTime.of(2026, 11, 28, 12, 30)));
        assertEquals(LocalDateTime.of(2026, 11, 28, 12, 30),
                com.xiaohongshu.common.util.JsonUtils.fromJsonString(
                        "\"2026-11-28 12:30:00\"", LocalDateTime.class));
        assertEquals("{}", com.xiaohongshu.common.util.JsonUtils.toJsonString(new Object()));
        assertEquals("null", com.xiaohongshu.common.util.JsonUtils.toJsonString(null));
    }
}
