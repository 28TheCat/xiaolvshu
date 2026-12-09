package com.xiaohongshu.note.enums;

/** 笔记是否可见。 */
public enum NoteVisibilityEnum {
    /** 可见 */
    VISIBLE(0),
    /** 不可见 */
    INVISIBLE(1);

    private final Integer code;

    /** 创建指定持久化编码的可见性状态。 */
    NoteVisibilityEnum(Integer code) {
        this.code = code;
    }

    /** 返回可见性状态的持久化编码。 */
    public Integer getCode() {
        return code;
    }
}
