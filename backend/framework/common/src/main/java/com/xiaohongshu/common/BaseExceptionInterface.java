package com.xiaohongshu.common;

/**
 * 业务异常与错误码基础契约接口
 * <p>
 * 统一规范各模块错误码枚举与自定义异常的错误码、错误信息获取方式，便于全局异常处理统一封装响应。
 */
public interface BaseExceptionInterface {
    /**
     * 获取业务错误码
     *
     * @return 错误码字符串
     */
    String getErrorCode();

    /**
     * 获取面向调用方或用户的错误提示信息
     *
     * @return 错误描述信息
     */
    String getErrorMessage();
}
