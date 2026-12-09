package com.xiaohongshu.note.exception;

import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.Response;
import feign.FeignException;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** 将笔记服务异常转换为统一响应结构。 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RejectedExecutionException.class)
    public ResponseEntity<Response<Void>> handleExecutorRejection(RejectedExecutionException exception) {
        log.warn("Note detail executor rejected a task", exception);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Response.fail("NOTE_503", "笔记详情服务繁忙，请稍后重试"));
    }

    /** 将业务错误码映射为对应 HTTP 状态及统一错误响应。 */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<Response<Void>> handleBusiness(BizException exception) {
        String errorCode = exception.getErrorCode();
        HttpStatus status = switch (errorCode) {
            case "NOTE-20000" -> HttpStatus.NOT_FOUND;
            case "NOTE-20001" -> HttpStatus.FORBIDDEN;
            case "NOTE-20002", "NOTE-20003", "NOTE-20004", "NOTE-20005" -> HttpStatus.BAD_REQUEST;
            case "COMMON_400" -> HttpStatus.BAD_REQUEST;
            case "COMMON_401" -> HttpStatus.UNAUTHORIZED;
            case "COMMON_403" -> HttpStatus.FORBIDDEN;
            case "COMMON_404" -> HttpStatus.NOT_FOUND;
            case "COMMON_500" -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        if (status.is5xxServerError()) {
            log.error("Note service business exception: {}", errorCode, exception);
        }
        return ResponseEntity.status(status).body(Response.fail(exception));
    }

    /** 将下游 Feign 调用错误转换为网关层可识别的错误响应。 */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Response<Void>> handleKvError(FeignException exception) {
        return switch (exception.status()) {
            case 404 -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(Response.fail(CommonErrorCode.NOT_FOUND));
            case -1, 503 -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Response.fail("NOTE_503", "笔记存储暂不可用"));
            default -> ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(Response.fail("NOTE_502", "笔记存储请求失败"));
        };
    }

    /** 记录未预期异常并返回通用系统错误。 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<Void>> handleUnexpected(Exception exception) {
        log.error("Unexpected error while processing note service request", exception);
        return ResponseEntity.internalServerError().body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
    }

    /** 统一处理 Spring MVC 异常，并保留参数校验失败的字段提示。 */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.value() == HttpStatus.GATEWAY_TIMEOUT.value()) {
            return super.handleExceptionInternal(exception, Response.fail("NOTE_504", "等待笔记详情下游响应超时"),
                    headers, status, request);
        }
        CommonErrorCode code = switch (status.value()) {
            case 400 -> CommonErrorCode.BAD_REQUEST;
            case 401 -> CommonErrorCode.UNAUTHORIZED;
            case 404 -> CommonErrorCode.NOT_FOUND;
            case 405 -> CommonErrorCode.METHOD_NOT_ALLOWED;
            case 415 -> CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> status.is5xxServerError() ? CommonErrorCode.SYSTEM_ERROR : CommonErrorCode.REQUEST_ERROR;
        };
        if (exception instanceof MethodArgumentNotValidException validation
                && validation.getBindingResult().getFieldError() != null) {
            String message = validation.getBindingResult().getFieldError().getDefaultMessage();
            return super.handleExceptionInternal(exception, Response.fail(code.getErrorCode(), message),
                    headers, status, request);
        }
        return super.handleExceptionInternal(exception, Response.fail(code), headers, status, request);
    }
}
