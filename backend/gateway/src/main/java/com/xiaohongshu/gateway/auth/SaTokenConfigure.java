package com.xiaohongshu.gateway.auth;

import cn.dev33.satoken.stp.StpUtil;
import com.xiaohongshu.common.BearerToken;
import com.xiaohongshu.common.PublicAuthRoutes;
import com.xiaohongshu.common.SessionVersionGuard;
import com.xiaohongshu.gateway.filter.AddUserId2HeaderFilter;
import java.util.regex.Pattern;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * 网关 Sa-Token 鉴权配置：将全局鉴权过滤器注册到 Spring 容器。
 */
@Configuration
public class SaTokenConfigure {
    /** 允许匿名读取的媒体资源路径，仅匹配 UUID 格式的资源 ID。 */
    private static final Pattern PUBLIC_MEDIA_PATH = Pattern.compile(
            "/media/(?:[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}|cover-v1/[0-9a-f]{64}\\.jpg)");

    /** 校验 Token 对应会话的版本，支持密码变更或全端登出后使旧 Token 失效。 */
    private final SessionVersionGuard sessions;

    /**
     * 创建会话版本校验器。
     *
     * @param jdbc 查询用户最新会话版本号所需的 JDBC 模板
     */
    public SaTokenConfigure(JdbcTemplate jdbc) {
        this.sessions = new SessionVersionGuard(jdbc);
    }

    /**
     * 注册网关全局鉴权过滤器。
     *
     * @return 对受保护的 {@code /api/**} 请求执行登录态校验的过滤器
     */
    @Bean
    public GlobalFilter gatewayAuthenticationFilter() {
        return new GatewayAuthenticationFilter(sessions);
    }

    private static final class GatewayAuthenticationFilter implements GlobalFilter, Ordered {
        private final SessionVersionGuard sessions;

        private GatewayAuthenticationFilter(SessionVersionGuard sessions) {
            this.sessions = sessions;
        }

        @Override
        public int getOrder() {
            // 在移除客户端伪造的 userId 并转发可信用户 ID 的过滤器之前执行。
            return -100;
        }

        @Override
        public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
            String path = exchange.getRequest().getURI().getPath();
            // 只拦截网关 API 路由，其他路径交由后续路由处理。
            if (!path.equals("/api") && !path.startsWith("/api/")) {
                return chain.filter(exchange);
            }

            String token = BearerToken.parseAuthorization(
                    exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION));

            // 去掉网关统一前缀后，按实际下游路径匹配公开接口。
            String upstreamPath = path.startsWith("/api/") ? path.substring(4) : path;
            String method = exchange.getRequest().getMethod().name();
            boolean publicMedia = ("GET".equals(method) || "HEAD".equals(method))
                    && PUBLIC_MEDIA_PATH.matcher(upstreamPath).matches();
            boolean publicRoute = PublicAuthRoutes.contains(method, upstreamPath) || publicMedia;
            if (publicRoute) {
                return chain.filter(exchange);
            }
            if (token == null) {
                return Mono.error(cn.dev33.satoken.exception.NotLoginException.newInstance(
                        StpUtil.TYPE, cn.dev33.satoken.exception.NotLoginException.NOT_TOKEN,
                        cn.dev33.satoken.exception.NotLoginException.NOT_TOKEN_MESSAGE, null));
            }

            // Redis 和 JDBC 都是阻塞调用，在工作线程上查询并校验会话。
            return Mono.fromCallable(() -> {
                // Sa-Token 使用生效的 token-name 和 loginType 拼接 Redis 键。
                Object loginId = StpUtil.getLoginIdByToken(token);
                if (loginId == null) {
                    throw cn.dev33.satoken.exception.NotLoginException.newInstance(
                            StpUtil.TYPE, cn.dev33.satoken.exception.NotLoginException.INVALID_TOKEN,
                            cn.dev33.satoken.exception.NotLoginException.INVALID_TOKEN_MESSAGE, null);
                }
                if (!sessions.isCurrent(loginId, SessionVersionGuard.tokenVersion(token))) {
                    throw new SessionRevokedException();
                }
                exchange.getAttributes().put(AddUserId2HeaderFilter.VERIFIED_USER_ID_ATTRIBUTE,
                        loginId.toString());
                return exchange;
            }).subscribeOn(Schedulers.boundedElastic()).flatMap(chain::filter);
        }

    }
}
