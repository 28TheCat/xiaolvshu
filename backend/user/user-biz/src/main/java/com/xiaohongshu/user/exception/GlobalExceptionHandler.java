package com.xiaohongshu.user.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.SessionVersionGuard;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** 用户服务全局 REST 异常处理器，将异常统一转换为公共响应格式。 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotLoginException.class)
    public ResponseEntity<Response<Void>> handleNotLoggedIn(NotLoginException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Response.fail(CommonErrorCode.UNAUTHORIZED));
    }

    @ExceptionHandler({NotPermissionException.class, NotRoleException.class})
    public ResponseEntity<Response<Void>> handleAccessDenied(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Response.fail(CommonErrorCode.FORBIDDEN));
    }

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Response<Void>> handleBusiness(BizException exception) {
        String code = exception.getErrorCode();
        HttpStatus status = switch (code) {
            case "COMMON_400" -> HttpStatus.BAD_REQUEST;
            case "COMMON_401" -> HttpStatus.UNAUTHORIZED;
            case "COMMON_403" -> HttpStatus.FORBIDDEN;
            case "COMMON_404" -> HttpStatus.NOT_FOUND;
            case "USER-20003" -> HttpStatus.NOT_FOUND;
            case "USER-20005", "USER-20006" -> HttpStatus.BAD_GATEWAY;
            case "COMMON_500" -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        if (status.is5xxServerError()) {
            LOG.error("User service business exception: {}", code, exception);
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
        LOG.warn("{} request error: {}", request.getRequestURI(), message);
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), message));
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class,
            SessionVersionGuard.VersionLookupException.class})
    public ResponseEntity<Response<Void>> handleStorageFailure(Exception exception) {
        LOG.error("User service storage unavailable", exception);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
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
            LOG.error("User service request processing failed", exception);
        }
        CommonErrorCode error = switch (status.value()) {
            case 400 -> CommonErrorCode.BAD_REQUEST;
            case 401 -> CommonErrorCode.UNAUTHORIZED;
            case 403 -> CommonErrorCode.FORBIDDEN;
            case 404 -> CommonErrorCode.NOT_FOUND;
            case 405 -> CommonErrorCode.METHOD_NOT_ALLOWED;
            case 415 -> CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> status.is5xxServerError() ? CommonErrorCode.SYSTEM_ERROR : CommonErrorCode.REQUEST_ERROR;
        };
        return super.handleExceptionInternal(exception, Response.fail(error), headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<Void>> handleUnexpected(Exception exception) {
        LOG.error("Unexpected error while processing user service request", exception);
        return ResponseEntity.internalServerError().body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Response<Void>> handleResponseStatus(ResponseStatusException exception) {
        HttpStatusCode status = exception.getStatusCode();
        if (status.value() == HttpStatus.BAD_GATEWAY.value()) {
            LOG.error("User service dependency unavailable", exception);
            return ResponseEntity.status(status).body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
        }
        return ResponseEntity.status(status).body(Response.fail(
                status.is5xxServerError() ? CommonErrorCode.SYSTEM_ERROR : CommonErrorCode.REQUEST_ERROR));
    }
}
