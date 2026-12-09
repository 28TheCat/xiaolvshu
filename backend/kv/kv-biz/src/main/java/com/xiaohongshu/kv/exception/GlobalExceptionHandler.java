package com.xiaohongshu.kv.exception;

import com.datastax.oss.driver.api.core.DriverTimeoutException;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.kv.enums.ResponseCodeEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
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

/** KV 服务统一 REST 异常处理器。 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Response<Void>> handleBusiness(BizException exception) {
        String code = exception.getErrorCode();
        HttpStatus status = HttpStatus.UNPROCESSABLE_ENTITY;
        if (CommonErrorCode.BAD_REQUEST.getErrorCode().equals(code)) {
            status = HttpStatus.BAD_REQUEST;
        } else if (ResponseCodeEnum.NOTE_CONTENT_NOT_FOUND.getErrorCode().equals(code)
                || CommonErrorCode.NOT_FOUND.getErrorCode().equals(code)) {
            status = HttpStatus.NOT_FOUND;
        } else if (CommonErrorCode.UNAUTHORIZED.getErrorCode().equals(code)) {
            status = HttpStatus.UNAUTHORIZED;
        } else if (CommonErrorCode.FORBIDDEN.getErrorCode().equals(code)) {
            status = HttpStatus.FORBIDDEN;
        } else if (CommonErrorCode.SYSTEM_ERROR.getErrorCode().equals(code)) {
            log.error("Business exception reported a system error", exception);
            return ResponseEntity.internalServerError().body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
        }
        return ResponseEntity.status(status).body(Response.fail(exception));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Response<Void>> handleConstraintViolation(ConstraintViolationException exception) {
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Response<Void>> handleIllegalArgument(HttpServletRequest request,
            IllegalArgumentException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = CommonErrorCode.BAD_REQUEST.getErrorMessage();
        }
        log.warn("{} request error, errorCode: {}, errorMessage: {}", request.getRequestURI(),
                CommonErrorCode.BAD_REQUEST.getErrorCode(), message);
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), message));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var error = exception.getBindingResult().getFieldError();
        String message = error != null && error.getDefaultMessage() != null
                ? error.getDefaultMessage() : CommonErrorCode.BAD_REQUEST.getErrorMessage();
        return super.handleExceptionInternal(exception,
                Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), message), headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            log.error("Request processing failed", exception);
        }
        CommonErrorCode code = switch (status.value()) {
            case 400 -> CommonErrorCode.BAD_REQUEST;
            case 401 -> CommonErrorCode.UNAUTHORIZED;
            case 403 -> CommonErrorCode.FORBIDDEN;
            case 404 -> CommonErrorCode.NOT_FOUND;
            case 405 -> CommonErrorCode.METHOD_NOT_ALLOWED;
            case 415 -> CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> status.is5xxServerError() ? CommonErrorCode.SYSTEM_ERROR : CommonErrorCode.REQUEST_ERROR;
        };
        return super.handleExceptionInternal(exception, Response.fail(code), headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<Void>> handleUnexpected(Exception exception) {
        log.error("Unexpected error while processing request", exception);
        return ResponseEntity.internalServerError().body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
    }

    @ExceptionHandler(DriverTimeoutException.class)
    public ResponseEntity<Response<Void>> handleStorageTimeout(DriverTimeoutException exception) {
        log.warn("Cassandra request timed out", exception);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Response.fail("KV_503", "存储请求超时"));
    }
}
