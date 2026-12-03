package com.xiaohongshu.common;

import lombok.Getter;

/**
 * 通用业务运行时异常
 * <p>
 * 用于在业务校验失败或流程受阻时主动中断执行并携带标准错误码，由全局异常处理器捕获后转换为统一错误响应。
 */
@Getter
public class BizException extends RuntimeException {
    /** 业务错误码 */
    private final String errorCode;
    /** 错误描述信息 */
    private final String errorMessage;

    /**
     * 基于标准异常接口构造业务异常实例
     *
     * @param exception 实现 {@link BaseExceptionInterface} 的错误码枚举或异常定义
     */
    public BizException(BaseExceptionInterface exception) {
        this(exception, exception.getErrorMessage());
    }

    public BizException(BaseExceptionInterface exception, String message) {
        super(message);
        this.errorCode = exception.getErrorCode();
        this.errorMessage = message;
    }
}
