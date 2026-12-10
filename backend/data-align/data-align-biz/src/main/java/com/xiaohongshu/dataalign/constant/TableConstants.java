package com.xiaohongshu.dataalign.constant;

import java.time.ZoneId;

/** Table naming helpers shared by data alignment jobs. */
public final class TableConstants {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

    private static final String TABLE_NAME_SEPARATE = "_";

    private TableConstants() {
    }

    /** Builds a table suffix in the form {@code yyyyMMdd_hashKey}. */
    public static String buildTableNameSuffix(String date, int hashKey) {
        return date + TABLE_NAME_SEPARATE + hashKey;
    }
}
