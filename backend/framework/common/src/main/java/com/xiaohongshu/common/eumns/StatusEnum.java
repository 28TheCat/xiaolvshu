package com.xiaohongshu.common.eumns;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用启停状态枚举
 * <p>
 * 用于标识数据记录、配置项或功能开关的启用与禁用状态。
 */
@Getter
@AllArgsConstructor
public enum StatusEnum {
    /** 启用状态 */
    ENABLE(0),
    /** 禁用状态 */
    DISABLED(1);

    /** 状态编码值 */
    private final Integer value;
}
