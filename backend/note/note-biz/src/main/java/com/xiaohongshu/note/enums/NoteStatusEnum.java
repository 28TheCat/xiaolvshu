package com.xiaohongshu.note.enums;

/** 笔记审核与展示状态。 */
public enum NoteStatusEnum {
    /** 待审核 */
    BE_EXAMINE(0),
    /** 已发布 */
    NORMAL(1),
    /** 被删除 */
    DELETED(2),
    /** 被下架 */
    DOWNED(3),
    /** 草稿 */
    DRAFT(4),
    /** 审核驳回，可由作者修改后重新提交 */
    REJECTED(5);

    public static final int API_PUBLISHED = 0;
    public static final int API_DRAFT = 1;
    public static final int API_PENDING = 2;
    public static final int API_REJECTED = 3;
    public static final int API_DOWNED = 4;
    public static final int API_DELETED = 5;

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

    /** Convert a database lifecycle code to its stable API/UI code. */
    public static Integer toApiCode(Integer storedStatus) {
        if (storedStatus == null) return null;
        for (NoteStatusEnum status : values()) {
            if (status.matches(storedStatus)) {
                return switch (status) {
                    case NORMAL -> API_PUBLISHED;
                    case DRAFT -> API_DRAFT;
                    case BE_EXAMINE -> API_PENDING;
                    case REJECTED -> API_REJECTED;
                    case DOWNED -> API_DOWNED;
                    case DELETED -> API_DELETED;
                };
            }
        }
        return storedStatus;
    }
}
