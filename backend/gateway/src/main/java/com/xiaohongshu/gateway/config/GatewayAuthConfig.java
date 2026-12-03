package com.xiaohongshu.gateway.config;

import cn.dev33.satoken.stp.StpLogic;
import com.xiaohongshu.common.BearerToken;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 网关 Sa-Token 逻辑配置。
 *
 * <p>基于 Sa-Token 定制 Bearer Token 解析规则。
 */
@Configuration
class GatewayAuthConfig {
    /**
     * 注册定制的 Sa-Token 逻辑处理器，统一从标准 Bearer 请求头读取令牌。
     *
     * @return 自定义的 {@link StpLogic} Bean 实例
     */
    @Bean
    StpLogic gatewayStpLogic() {
        return new StpLogic("login") {
            /**
             * 重写原始 Token 读取逻辑，优先支持标准 {@code Authorization: Bearer <token>} 格式。
             *
             * @return 解析到的原始 Token 字符串，未携带或格式不符时返回 {@code null}
             */
            @Override
            public String getTokenValueNotCut() {
                return BearerToken.read(splicingKeyJustCreatedSave(), getConfigOrGlobal().getIsReadHeader(),
                        super::getTokenValueNotCut);
            }
        };
    }
}
