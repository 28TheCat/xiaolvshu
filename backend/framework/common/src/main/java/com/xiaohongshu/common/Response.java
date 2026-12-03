package com.xiaohongshu.common;

import java.io.Serializable;
import lombok.Data;

/**
 * 统一接口响应结果包装类。
 * <p>
 * 用于规范全站 HTTP/RPC 接口返回结构，封装调用成功标识、错误码、提示信息及泛型业务数据。
 *
 * @param <T> 响应携带的业务数据类型
 */
@Data
public class Response<T> implements Serializable {
    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 请求是否成功，默认 {@code true} */
    private boolean success = true;
    /** 响应提示信息（通常在失败时返回具体错误描述） */
    private String message;
    /** 业务错误码（成功时为 {@code null}） */
    private String errorCode;
    /** 业务返回数据载荷 */
    private T data;

    /**
     * 构建无返回数据的成功响应。
     *
     * @param <T> 响应数据类型
     * @return 成功响应对象
     */
    public static <T> Response<T> success() {
        return new Response<>();
    }

    /**
     * 构建携带业务数据的成功响应。
     *
     * @param data 业务数据对象
     * @param <T>  响应数据类型
     * @return 封装了数据的成功响应对象
     */
    public static <T> Response<T> success(T data) {
        Response<T> response = new Response<>();
        response.setData(data);
        return response;
    }

    /**
     * 构建默认失败响应（无错误码与提示信息）。
     *
     * @param <T> 响应数据类型
     * @return 失败响应对象
     */
    public static <T> Response<T> fail() {
        Response<T> response = new Response<>();
        response.setSuccess(false);
        return response;
    }

    /**
     * 构建仅包含错误提示信息的失败响应。
     *
     * @param errorMessage 错误描述信息
     * @param <T>          响应数据类型
     * @return 失败响应对象
     */
    public static <T> Response<T> fail(String errorMessage) {
        return fail(null, errorMessage);
    }

    /**
     * 构建包含错误码与错误提示信息的失败响应。
     *
     * @param errorCode    业务错误码
     * @param errorMessage 错误描述信息
     * @param <T>          响应数据类型
     * @return 失败响应对象
     */
    public static <T> Response<T> fail(String errorCode, String errorMessage) {
        Response<T> response = fail();
        response.setErrorCode(errorCode);
        response.setMessage(errorMessage);
        return response;
    }

    /**
     * 根据业务异常构建失败响应。
     *
     * @param bizException 业务异常实例
     * @param <T>          响应数据类型
     * @return 失败响应对象
     */
    public static <T> Response<T> fail(BizException bizException) {
        return fail(bizException.getErrorCode(), bizException.getErrorMessage());
    }

    /**
     * 根据通用异常接口（如错误码枚举）构建失败响应。
     *
     * @param exception 实现 {@link BaseExceptionInterface} 的错误定义
     * @param <T>       响应数据类型
     * @return 失败响应对象
     */
    public static <T> Response<T> fail(BaseExceptionInterface exception) {
        return fail(exception.getErrorCode(), exception.getErrorMessage());
    }
}
