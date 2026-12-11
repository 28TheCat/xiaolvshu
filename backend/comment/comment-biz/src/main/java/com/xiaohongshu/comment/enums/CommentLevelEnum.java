package com.xiaohongshu.comment.enums;

/** 评论层级，与 t_comment.level 存储值一致。 */
public enum CommentLevelEnum {
    ONE((byte) 0),
    TWO((byte) 1);

    private final byte code;

    CommentLevelEnum(byte code) {
        this.code = code;
    }

    public byte getCode() {
        return code;
    }

    public static CommentLevelEnum valueOf(Byte code) {
        if (code == null) return null;
        for (CommentLevelEnum level : values()) {
            if (level.code == code) return level;
        }
        return null;
    }
}
