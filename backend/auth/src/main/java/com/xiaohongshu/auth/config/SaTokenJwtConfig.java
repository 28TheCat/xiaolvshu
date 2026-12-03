package com.xiaohongshu.auth.config;

import cn.dev33.satoken.stp.StpLogic;
import com.xiaohongshu.common.BearerToken;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Sa-Token opaque token configuration with standard Bearer header support.
 */
@Configuration
public class SaTokenJwtConfig {
    @Bean
    public StpLogic stpLogic() {
        return new StpLogic("login") {
            @Override
            public String getTokenValueNotCut() {
                // 优先支持刚签发的临时 Token 及 Bearer 请求头格式，不命中时回退到 Sa-Token 默认提取逻辑
                return BearerToken.read(splicingKeyJustCreatedSave(), getConfigOrGlobal().getIsReadHeader(),
                        super::getTokenValueNotCut);
            }
        };
    }
}
