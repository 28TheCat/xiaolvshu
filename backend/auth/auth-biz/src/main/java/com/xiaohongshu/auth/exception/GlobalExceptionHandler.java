package com.xiaohongshu.auth.exception;

import com.xiaohongshu.auth.enums.ResponseCodeEnum;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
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

/**
 * 全局 REST 异常处理器。
 * 将认证、权限、业务和请求校验异常转换为统一响应格式，并映射到合适的 HTTP 状态码。
 * 继承 {@link ResponseEntityExceptionHandler} 以统一处理 Spring MVC 内置异常。
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 未登录时返回 401 未授权响应。 */
    @ExceptionHandler(cn.dev33.satoken.exception.NotLoginException.class)
    public ResponseEntity<Response<Void>> handleNotLoggedIn(cn.dev33.satoken.exception.NotLoginException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Response.fail(CommonErrorCode.UNAUTHORIZED));
    }

    /** 缺少所需权限或角色时返回 403 禁止访问响应。 */
    @ExceptionHandler({cn.dev33.satoken.exception.NotPermissionException.class, cn.dev33.satoken.exception.NotRoleException.class})
    public ResponseEntity<Response<Void>> handleAccessDenied(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Response.fail(CommonErrorCode.FORBIDDEN));
    }

    /** 请求触发认证限流时返回 429 响应。 */
    @ExceptionHandler(com.xiaohongshu.auth.service.AuthRateLimiter.RateLimitException.class)
    public ResponseEntity<Response<Void>> handleRateLimit() {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(Response.fail(ResponseCodeEnum.RATE_LIMIT_EXCEEDED));
    }

    /**
     * 根据业务错误码选择 HTTP 状态，并返回业务异常携带的统一错误响应。
     * 未单独映射的业务错误默认使用 422；系统错误记录日志并返回 500。
     */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<Response<Void>> handleBusiness(BizException exception) {
        String code = exception.getErrorCode();
        HttpStatus status = HttpStatus.UNPROCESSABLE_ENTITY;
        if (ResponseCodeEnum.VERIFICATION_CODE_SEND_FREQUENTLY.getErrorCode().equals(code)) {
            status = HttpStatus.TOO_MANY_REQUESTS;
        } else if (CommonErrorCode.BAD_REQUEST.getErrorCode().equals(code)) {
            status = HttpStatus.BAD_REQUEST;
        } else if (ResponseCodeEnum.LOGIN_TYPE_ERROR.getErrorCode().equals(code)) {
            status = HttpStatus.BAD_REQUEST;
        } else if (ResponseCodeEnum.VERIFICATION_CODE_ERROR.getErrorCode().equals(code)
                || ResponseCodeEnum.USER_NOT_FOUND.getErrorCode().equals(code)
                || ResponseCodeEnum.PHONE_OR_PASSWORD_ERROR.getErrorCode().equals(code)
                || CommonErrorCode.UNAUTHORIZED.getErrorCode().equals(code)) {
            status = HttpStatus.UNAUTHORIZED;
        } else if (CommonErrorCode.FORBIDDEN.getErrorCode().equals(code)) {
            status = HttpStatus.FORBIDDEN;
        } else if (ResponseCodeEnum.SMS_UNAVAILABLE.getErrorCode().equals(code)) {
            status = HttpStatus.SERVICE_UNAVAILABLE;
        } else if (CommonErrorCode.SYSTEM_ERROR.getErrorCode().equals(code)) {
            log.error("Business exception reported a system error", exception);
            return ResponseEntity.internalServerError().body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
        }
        return ResponseEntity.status(status).body(Response.fail(exception));
    }

    /** 请求参数约束校验失败时返回 400 响应。 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Response<Void>> handleConstraintViolation(ConstraintViolationException exception) {
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST));
    }

    /** 前置参数校验（如 Guava Preconditions.checkArgument）失败时返回 400 响应。 */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Response<Void>> handleIllegalArgument(HttpServletRequest request,
            IllegalArgumentException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = CommonErrorCode.BAD_REQUEST.getErrorMessage();
        }
        String errorCode = CommonErrorCode.BAD_REQUEST.getErrorCode();
        log.warn("{} request error, errorCode: {}, errorMessage: {}", request.getRequestURI(), errorCode, message);
        return ResponseEntity.badRequest().body(Response.fail(errorCode, message));
    }

    /**
     * 处理请求体对象的字段校验失败，优先将首个字段错误信息放入统一响应。
     */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var error = exception.getBindingResult().getFieldError();
        String message = error != null && error.getDefaultMessage() != null
                ? error.getDefaultMessage() : CommonErrorCode.BAD_REQUEST.getErrorMessage();
        return super.handleExceptionInternal(exception, Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), message),
                headers, status, request);
    }

    /**
     * 统一转换 Spring MVC 异常响应，并按 HTTP 状态映射公共错误码。
     * 对服务端错误记录异常日志。
     */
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

    /** 会话版本信息不可用时记录错误并返回 503 服务不可用响应。 */
    @ExceptionHandler({com.xiaohongshu.common.SessionVersionGuard.VersionLookupException.class,
            com.xiaohongshu.auth.service.UserDataClient.UserDataUnavailableException.class})
    public ResponseEntity<Response<Void>> handleUserDataUnavailable(RuntimeException exception) {
        log.error("User data lookup failed", exception);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
    }

    /** 兜底处理未被其他处理器捕获的异常，记录日志并返回 500 响应。 */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<Void>> handleUnexpected(Exception exception) {
        log.error("Unexpected error while processing request", exception);
        return ResponseEntity.internalServerError().body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
    }
}
