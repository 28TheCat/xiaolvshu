package com.xiaohongshu.common.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.YearMonthDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.YearMonthSerializer;
import com.xiaohongshu.jackson.constant.DateConstants;

import java.util.Map;
import java.util.TimeZone;

/** JSON serialization helpers using the project's shared Jackson settings. */
public final class JsonUtils {
    private static final ObjectMapper OBJECT_MAPPER = createObjectMapper();

    private JsonUtils() {
    }

    public static String toJsonString(Object value) {
        try {
            return OBJECT_MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Failed to serialize value as JSON", exception);
        }
    }

    public static <T> T fromJsonString(String json, Class<T> valueType) {
        try {
            return OBJECT_MAPPER.readValue(json, valueType);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Failed to deserialize JSON", exception);
        }
    }

    /** Converts a JSON object string to a map with string keys and Jackson-decoded values. */
    public static Map<String, Object> fromJsonStringToMap(String json) {
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Failed to deserialize JSON object as map", exception);
        }
    }

    private static ObjectMapper createObjectMapper() {
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(new LocalDateTimeSerializer(DateConstants.DATE_TIME_FORMATTER));
        javaTimeModule.addDeserializer(java.time.LocalDateTime.class,
                new LocalDateTimeDeserializer(DateConstants.DATE_TIME_FORMATTER));
        javaTimeModule.addSerializer(new LocalDateSerializer(DateConstants.DATE_FORMATTER));
        javaTimeModule.addDeserializer(java.time.LocalDate.class,
                new LocalDateDeserializer(DateConstants.DATE_FORMATTER));
        javaTimeModule.addSerializer(new LocalTimeSerializer(DateConstants.TIME_FORMATTER));
        javaTimeModule.addDeserializer(java.time.LocalTime.class,
                new LocalTimeDeserializer(DateConstants.TIME_FORMATTER));
        javaTimeModule.addSerializer(new YearMonthSerializer(DateConstants.YEAR_MONTH_FORMATTER));
        javaTimeModule.addDeserializer(java.time.YearMonth.class,
                new YearMonthDeserializer(DateConstants.YEAR_MONTH_FORMATTER));

        return new ObjectMapper()
                .registerModule(javaTimeModule)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                .setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
    }
}
