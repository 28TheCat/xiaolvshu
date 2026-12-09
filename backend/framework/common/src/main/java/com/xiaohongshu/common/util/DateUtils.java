package com.xiaohongshu.common.util;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;

/** 日期时间工具。 */
public final class DateUtils {

    private DateUtils() {
    }

    /** 将本地日期时间按系统默认时区转换为 Unix 毫秒时间戳。 */
    public static long toTimestamp(LocalDateTime dateTime) {
        return Objects.requireNonNull(dateTime, "dateTime 不能为空")
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli();
    }
}
