package com.xiaohongshu.common.eumns;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 逻辑删除状态枚举，用于统一标识业务数据是否处于软删除状态。
 */
@Getter
@AllArgsConstructor
public enum DeletedEnum {
    /** 已删除 */
    YES(true),
    /** 未删除（正常有效状态） */
    NO(false);

    /** 逻辑删除对应的布尔标识值（{@code true} 表示已删除，{@code false} 表示未删除） */
    private final Boolean value;
}
