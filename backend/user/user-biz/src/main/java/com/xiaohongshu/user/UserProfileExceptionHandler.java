package com.xiaohongshu.user;

import cn.dev33.satoken.exception.NotLoginException;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.SessionVersionGuard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class UserProfileExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(UserProfileExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    ResponseEntity<Response<Void>> businessError(BizException ex) {
        HttpStatus status = switch (ex.getErrorCode()) {
            case "COMMON_400" -> HttpStatus.BAD_REQUEST;
            case "COMMON_401" -> HttpStatus.UNAUTHORIZED;
            case "COMMON_404" -> HttpStatus.NOT_FOUND;
            case "USER-20005", "USER-20006" -> HttpStatus.BAD_GATEWAY;
            default -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return ResponseEntity.status(status).body(Response.fail(ex));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Response<Void>> illegalArgument(IllegalArgumentException ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            message = CommonErrorCode.BAD_REQUEST.getErrorMessage();
        }
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), message));
    }

    @ExceptionHandler(NotLoginException.class)
    ResponseEntity<Response<Void>> notLoggedIn() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Response.fail(CommonErrorCode.UNAUTHORIZED));
    }

    @ExceptionHandler({DataAccessException.class, TransactionException.class, SessionVersionGuard.VersionLookupException.class})
    ResponseEntity<Response<Void>> storageError(Exception ex) {
        LOG.error("User service storage unavailable", ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Response.fail(CommonErrorCode.SYSTEM_ERROR));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        CommonErrorCode error = switch (status.value()) {
            case 400 -> CommonErrorCode.BAD_REQUEST;
            case 404 -> CommonErrorCode.NOT_FOUND;
            case 405 -> CommonErrorCode.METHOD_NOT_ALLOWED;
            case 415 -> CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> status.is4xxClientError() ? CommonErrorCode.REQUEST_ERROR : CommonErrorCode.SYSTEM_ERROR;
        };
        return super.handleExceptionInternal(ex, Response.fail(error), headers, status, request);
    }
}
