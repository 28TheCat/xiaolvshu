package com.xiaohongshu.search.exception;

import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/** Consistent error responses for search API validation and query errors. */
@RestControllerAdvice
public class SearchExceptionHandler {

    @ExceptionHandler({IllegalArgumentException.class, HandlerMethodValidationException.class})
    public ResponseEntity<Response<Void>> handleBadRequest(Exception exception) {
        String message = exception instanceof IllegalArgumentException && exception.getMessage() != null
                ? exception.getMessage() : CommonErrorCode.BAD_REQUEST.getErrorMessage();
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), message));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Response<Void>> handleInvalidBody(MethodArgumentNotValidException exception) {
        var fieldError = exception.getBindingResult().getFieldError();
        String message = fieldError == null ? CommonErrorCode.BAD_REQUEST.getErrorMessage() : fieldError.getDefaultMessage();
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), message));
    }
}
