package com.xiaohongshu.count.consumer;

import com.google.common.util.concurrent.RateLimiter;
import com.xiaohongshu.common.util.JsonUtils;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Shared parsing and validation for aggregated user-count delta messages. */
final class CountDeltaMessageParser {

    private CountDeltaMessageParser() {
    }

    static RateLimiter createRateLimiter(double ratePerSecond, String countName) {
        if (!Double.isFinite(ratePerSecond) || ratePerSecond <= 0) {
            throw new IllegalArgumentException(countName + "入库消费速率必须为大于 0 的有限值");
        }
        return RateLimiter.create(ratePerSecond);
    }

    static Map<Long, Long> parse(String body, String countName) {
        Map<String, Object> message = JsonUtils.fromJsonStringToMap(body);
        if (message == null || message.isEmpty()) {
            return new LinkedHashMap<>();
        }

        Map<Long, Long> deltasByUserId = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : message.entrySet()) {
            long userId = parseUserId(entry.getKey(), countName);
            long delta = parseInteger(entry.getValue(), "delta", countName);
            deltasByUserId.merge(userId, delta, Long::sum);
        }
        return deltasByUserId;
    }

    private static long parseUserId(String value, String countName) {
        try {
            long userId = Long.parseLong(value);
            if (userId <= 0) {
                throw new IllegalArgumentException(countName + "数入库消息中的 userId 必须为正数");
            }
            return userId;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(countName + "数入库消息中的 userId 无效: " + value, exception);
        }
    }

    private static long parseInteger(Object value, String fieldName, String countName) {
        if (!(value instanceof Number number)) {
            throw new IllegalArgumentException(countName + "数入库消息中的 " + fieldName + " 必须为整数");
        }
        try {
            return new BigDecimal(number.toString()).longValueExact();
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new IllegalArgumentException(countName + "数入库消息中的 " + fieldName + " 必须为整数", exception);
        }
    }
}
