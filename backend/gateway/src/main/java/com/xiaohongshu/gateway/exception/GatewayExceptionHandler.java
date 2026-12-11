package com.xiaohongshu.gateway.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.SessionVersionGuard.VersionLookupException;
import com.xiaohongshu.gateway.auth.SessionRevokedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.netty.http.client.PrematureCloseException;
import reactor.core.publisher.Mono;

@Component
@Order(-2)
class GatewayExceptionHandler implements ErrorWebExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GatewayExceptionHandler.class);

    private final ObjectMapper objectMapper;

    GatewayExceptionHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable exception) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(exception);
        }

        HttpStatusCode status;
        Response<Void> body;
        if (exception instanceof SessionRevokedException) {
            status = HttpStatus.UNAUTHORIZED;
            body = Response.fail(CommonErrorCode.UNAUTHORIZED.getErrorCode(), "当前会话已失效，请重新登录");
            exchange.getResponse().getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        } else if (exception instanceof NotLoginException notLogin) {
            status = HttpStatus.UNAUTHORIZED;
            String message = switch (notLogin.getType()) {
                case NotLoginException.NOT_TOKEN -> exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION) == null
                        ? "请先登录后再访问" : "登录凭证格式错误，请使用 Bearer Token";
                case NotLoginException.NO_PREFIX -> "登录凭证格式错误，请使用 Bearer Token";
                case NotLoginException.TOKEN_TIMEOUT -> "登录已过期，请重新登录";
                case NotLoginException.BE_REPLACED, NotLoginException.KICK_OUT -> "当前会话已结束，请重新登录";
                case NotLoginException.INVALID_TOKEN -> "登录凭证无效或已失效，请重新登录";
                default -> "登录已失效，请重新登录";
            };
            body = Response.fail(CommonErrorCode.UNAUTHORIZED.getErrorCode(), message);
            exchange.getResponse().getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        } else if (exception instanceof NotPermissionException || exception instanceof NotRoleException) {
            status = HttpStatus.FORBIDDEN;
            body = Response.fail(CommonErrorCode.FORBIDDEN);
        } else if (exception instanceof VersionLookupException || exception instanceof DataAccessException) {
            log.error("Gateway session validation is unavailable", exception);
            status = HttpStatus.SERVICE_UNAVAILABLE;
            body = Response.fail(CommonErrorCode.SYSTEM_ERROR.getErrorCode(), "登录校验服务暂不可用，请稍后重试");
        } else if (exception instanceof WebClientRequestException
                || exception instanceof PrematureCloseException) {
            if (exception instanceof WebClientRequestException requestException) {
                log.warn("Gateway could not reach upstream {} {}", requestException.getMethod(), requestException.getUri());
            } else {
                log.warn("Gateway upstream closed the connection before responding", exception);
            }
            status = HttpStatus.BAD_GATEWAY;
            body = Response.fail("GATEWAY_502", "下游服务暂不可用，请稍后重试");
        } else if (exception instanceof ResponseStatusException statusException) {
            status = statusException.getStatusCode();
            body = Response.fail(errorCode(status));
        } else {
            log.error("Gateway request processing failed", exception);
            status = HttpStatus.INTERNAL_SERVER_ERROR;
            body = Response.fail(CommonErrorCode.SYSTEM_ERROR);
        }

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return Mono.fromCallable(() -> objectMapper.writeValueAsBytes(body))
                .flatMap(bytes -> exchange.getResponse().writeWith(
                        Mono.just(exchange.getResponse().bufferFactory().wrap(bytes))));
    }

    private static CommonErrorCode errorCode(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> CommonErrorCode.BAD_REQUEST;
            case 401 -> CommonErrorCode.UNAUTHORIZED;
            case 403 -> CommonErrorCode.FORBIDDEN;
            case 404 -> CommonErrorCode.NOT_FOUND;
            case 405 -> CommonErrorCode.METHOD_NOT_ALLOWED;
            case 415 -> CommonErrorCode.UNSUPPORTED_MEDIA_TYPE;
            default -> status.is5xxServerError() ? CommonErrorCode.SYSTEM_ERROR : CommonErrorCode.REQUEST_ERROR;
        };
    }
}
