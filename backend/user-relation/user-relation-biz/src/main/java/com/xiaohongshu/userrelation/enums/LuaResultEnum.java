package com.xiaohongshu.userrelation.enums;

/** 用户关系 Lua 脚本执行结果。 */
public enum LuaResultEnum {
    FOLLOWING_LIST_NOT_EXISTS(-1L),
    FOLLOW_ADDED(0L),
    FOLLOWING_COUNT_LIMIT(-2L),
    FOLLOW_ALREADY_EXISTS(-3L),
    NOT_FOLLOWED(-4L),
    FOLLOW_EVENT_STALE(-5L);

    private final Long resultCode;

    LuaResultEnum(Long resultCode) {
        this.resultCode = resultCode;
    }

    public Long getResultCode() {
        return resultCode;
    }

    public static LuaResultEnum fromResultCode(Long resultCode) {
        for (LuaResultEnum result : values()) {
            if (result.resultCode.equals(resultCode)) {
                return result;
            }
        }
        throw new IllegalArgumentException("未知的 Lua 脚本结果码: " + resultCode);
    }
}
