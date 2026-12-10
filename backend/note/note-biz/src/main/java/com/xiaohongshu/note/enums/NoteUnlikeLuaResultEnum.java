package com.xiaohongshu.note.enums;

import java.util.Objects;

/** 笔记取消点赞 Lua 脚本执行结果。 */
public enum NoteUnlikeLuaResultEnum {
    /** 点赞关系已移除。 */
    NOTE_LIKED(1L),
    /** 点赞关系不存在。 */
    NOTE_NOT_LIKED(0L),
    ;

    private final Long code;

    NoteUnlikeLuaResultEnum(Long code) {
        this.code = code;
    }

    /** 根据结果 code 获取对应枚举。 */
    public static NoteUnlikeLuaResultEnum valueOf(Long code) {
        for (NoteUnlikeLuaResultEnum result : values()) {
            if (Objects.equals(code, result.getCode())) {
                return result;
            }
        }
        return null;
    }

    public Long getCode() {
        return code;
    }
}
