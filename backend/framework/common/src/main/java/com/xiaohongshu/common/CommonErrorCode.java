package com.xiaohongshu.common;

import lombok.Getter;

/**
 * 全局通用错误码枚举
 * <p>
 * 定义跨模块复用的 HTTP 语义错误与系统级基础错误码，实现 {@link BaseExceptionInterface} 契约。
 */
@Getter
public enum CommonErrorCode implements BaseExceptionInterface {
    /** 请求参数不合法或校验失败 */
    BAD_REQUEST("COMMON_400", "请求参数错误"),
    /** 未登录或认证凭证无效 */
    UNAUTHORIZED("COMMON_401", "请先登录"),
    /** 已认证但无权访问目标资源 */
    FORBIDDEN("COMMON_403", "没有权限执行此操作"),
    /** 请求的资源或接口路径不存在 */
    NOT_FOUND("COMMON_404", "请求的资源不存在"),
    /** HTTP 请求方法不被目标接口支持 */
    METHOD_NOT_ALLOWED("COMMON_405", "请求方法不支持"),
    /** 请求体的 Content-Type 不受支持 */
    UNSUPPORTED_MEDIA_TYPE("COMMON_415", "请求内容类型不支持"),
    /** 通用业务规则校验未通过 */
    BUSINESS_ERROR("COMMON_422", "业务处理失败"),
    /** 其他客户端请求级异常兜底 */
    REQUEST_ERROR("COMMON_4XX", "请求无法处理"),
    /** 服务端未预期系统异常兜底 */
    SYSTEM_ERROR("COMMON_500", "系统异常，请稍后重试");

    /** 错误码标识 */
    private final String errorCode;
    /** 面向用户的错误提示文本 */
    private final String errorMessage;

    /**
     * 构造通用错误码枚举项
     *
     * @param errorCode    错误码标识
     * @param errorMessage 错误描述信息
     */
    CommonErrorCode(String errorCode, String errorMessage) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }
}
