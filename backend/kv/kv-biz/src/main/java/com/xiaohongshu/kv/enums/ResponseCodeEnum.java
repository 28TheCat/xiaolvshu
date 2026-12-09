package com.xiaohongshu.kv.enums;

import com.xiaohongshu.common.BaseExceptionInterface;

/** KV 服务业务响应码。 */
public enum ResponseCodeEnum implements BaseExceptionInterface {
    NOTE_CONTENT_NOT_FOUND("KV-20000", "该笔记内容不存在");

    private final String errorCode;
    private final String errorMessage;

    ResponseCodeEnum(String errorCode, String errorMessage) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    @Override
    public String getErrorCode() {
        return errorCode;
    }

    @Override
    public String getErrorMessage() {
        return errorMessage;
    }
}
