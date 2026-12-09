package com.xiaohongshu.note.enums;

/** 笔记审核与展示状态。 */
public enum NoteStatusEnum {
    /** 待审核 */
    BE_EXAMINE(0),
    /** 正常展示 */
    NORMAL(1),
    /** 被删除 */
    DELETED(2),
    /** 被下架 */
    DOWNED(3);

    private final Integer code;

    /** 创建指定持久化编码的笔记状态。 */
    NoteStatusEnum(Integer code) {
        this.code = code;
    }

    /** 返回笔记状态的持久化编码。 */
    public Integer getCode() {
        return code;
    }

    /** 判断数据库中的状态值是否为当前状态。 */
    public boolean matches(Integer storedStatus) {
        return storedStatus != null && code.intValue() == storedStatus.intValue();
    }
}
