package com.xiaohongshu.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 统一响应包装类 {@link Response} 单元测试，验证成功响应与各类失败响应的构建行为。
 */
class ResponseTest {
    /** 测试用模拟异常接口实例 */
    private final BaseExceptionInterface error = new BaseExceptionInterface() {
        public String getErrorCode() { return "E001"; }
        public String getErrorMessage() { return "操作失败"; }
    };

    /**
     * 测试成功响应工厂方法。
     * 预期结果：无参及带数据参数的 {@code Response.success} 均标记为成功，并正确携带返回数据。
     */
    @Test
    void successResponsesCarryOptionalData() {
        assertTrue(Response.success().isSuccess());
        Response<String> response = Response.success("data");
        assertTrue(response.isSuccess());
        assertEquals("data", response.getData());
    }

    /**
     * 测试失败响应工厂方法及业务异常转换。
     * 预期结果：通过错误消息、错误码、{@link BizException} 或 {@link BaseExceptionInterface} 构建的失败响应均保留原始错误码与提示信息。
     */
    @Test
    void failureFactoriesPreserveErrorDetails() {
        assertFalse(Response.fail().isSuccess());
        assertEquals("操作失败", Response.fail("操作失败").getMessage());
        assertEquals("E001", Response.fail("E001", "操作失败").getErrorCode());
        BizException exception = new BizException(error);
        assertEquals("操作失败", exception.getMessage());
        // 同时验证由业务异常和异常接口直接构造的失败响应均能一致保留错误详情
        for (Response<?> response : new Response<?>[] {Response.fail(exception), Response.fail(error)}) {
            assertFalse(response.isSuccess());
            assertEquals("E001", response.getErrorCode());
            assertEquals("操作失败", response.getMessage());
        }
    }
}
