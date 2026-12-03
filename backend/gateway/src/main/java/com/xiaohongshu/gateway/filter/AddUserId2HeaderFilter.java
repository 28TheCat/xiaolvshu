package com.xiaohongshu.gateway.filter;

import com.xiaohongshu.common.constant.GlobalConstants;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Removes client-supplied user IDs and forwards only the ID verified by the gateway.
 */
@Component
public class AddUserId2HeaderFilter implements GlobalFilter, Ordered {
    public static final String VERIFIED_USER_ID_ATTRIBUTE = AddUserId2HeaderFilter.class.getName() + ".verifiedUserId";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String userId = exchange.getAttribute(VERIFIED_USER_ID_ATTRIBUTE);
        ServerHttpRequest request = exchange.getRequest().mutate().headers(headers -> {
            headers.remove(GlobalConstants.USER_ID_HEADER);
            if (userId != null) {
                headers.set(GlobalConstants.USER_ID_HEADER, userId);
            }
        }).build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        return -99;
    }
}
