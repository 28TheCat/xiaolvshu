package com.xiaohongshu.common.feign;

import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.common.constant.GlobalConstants;
import feign.RequestInterceptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(RequestInterceptor.class)
public class UserIdFeignAutoConfiguration {
    @Bean
    RequestInterceptor userIdFeignRequestInterceptor() {
        return template -> {
            String header = GlobalConstants.USER_ID_HEADER;
            Long userId = UserContext.getUserId();
            template.removeHeader(header);
            if (userId != null) {
                template.header(header, userId.toString());
            }
        };
    }
}
