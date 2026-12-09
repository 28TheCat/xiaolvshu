package com.xiaohongshu.userrelation.exception;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Response<Void>> handleBusiness(BizException exception) {
        return ResponseEntity.unprocessableEntity().body(Response.fail(exception));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Response<Void>> handleInvalidBody(MethodArgumentNotValidException exception) {
        var fieldError = exception.getBindingResult().getFieldError();
        String message = fieldError == null ? CommonErrorCode.BAD_REQUEST.getErrorMessage()
                : fieldError.getDefaultMessage();
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), message));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Response<Void>> handleConstraintViolation(ConstraintViolationException exception) {
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Response<Void>> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(),
                exception.getMessage()));
    }
}
