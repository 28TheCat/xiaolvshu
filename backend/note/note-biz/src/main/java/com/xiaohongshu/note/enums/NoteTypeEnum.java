package com.xiaohongshu.note.enums;

import java.util.Objects;

/** 笔记类型定义及其持久化编码。 */
public enum NoteTypeEnum {

    /** 图文笔记。 */
    IMAGE_TEXT(0, "图文"),
    /** 视频笔记。 */
    VIDEO(1, "视频");

    private final Integer code;
    private final String description;

    /** 创建笔记类型及其持久化编码和展示名称。 */
    NoteTypeEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    /** 返回持久化编码。 */
    public Integer getCode() {
        return code;
    }

    /** 返回面向用户的类型名称。 */
    public String getDescription() {
        return description;
    }

    /**
     * 判断笔记类型编码是否有效。
     *
     * @param code 笔记类型编码
     * @return 编码对应图文或视频类型时返回 {@code true}，否则返回 {@code false}
     */
    public static boolean isValid(Integer code) {
        for (NoteTypeEnum type : values()) {
            if (Objects.equals(code, type.code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 根据持久化编码解析笔记类型。
     *
     * @param code 持久化类型编码
     * @return 对应的笔记类型；未匹配时返回 {@code null}
     */
    public static NoteTypeEnum getByCode(Integer code) {
        for (NoteTypeEnum type : values()) {
            if (Objects.equals(code, type.code)) {
                return type;
            }
        }
        return null;
    }
}
    /** 根据编码判断笔记类型是否有效。 */
    /** 根据持久化编码解析笔记类型；未匹配时返回 {@code null}。 */
