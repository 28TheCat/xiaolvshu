package com.xiaohongshu.storage.controller;

import com.aliyun.oss.OSSException;
import com.xiaohongshu.common.Response;
import io.minio.errors.ErrorResponseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** 将对象存储异常转换为统一 HTTP 响应。 */
@RestControllerAdvice
class StorageExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(StorageExceptionHandler.class);

    /** 映射云存储异常，并将对象不存在与供应商故障区分处理。 */
    @ExceptionHandler(Exception.class)
    ResponseEntity<Response<Void>> storageFailure(Exception exception) {
        String providerCode = null;
        if (exception instanceof OSSException oss) {
            providerCode = oss.getErrorCode();
        } else if (exception instanceof ErrorResponseException minio) {
            providerCode = minio.errorResponse().code();
        }
        if ("NoSuchKey".equals(providerCode)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Response.fail("文件不存在"));
        }
        log.warn("Object storage request failed ({}, provider code: {})", exception.getClass().getSimpleName(), providerCode);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Response.fail("对象存储暂不可用，请稍后重试"));
    }

    /** 统一处理请求校验及 HTTP 状态异常。 */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String message = exception instanceof ResponseStatusException responseStatus && responseStatus.getReason() != null
                ? responseStatus.getReason() : switch (status.value()) {
                    case 413 -> "上传文件超过大小限制";
                    case 415 -> "不支持的文件格式";
                    default -> "文件请求无效";
                };
        return super.handleExceptionInternal(exception, Response.fail(message), headers, status, request);
    }
}
