package com.xiaohongshu.user.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;
import com.xiaohongshu.common.BearerToken;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.SessionVersionGuard;
import com.xiaohongshu.common.UserContext;
import jakarta.servlet.Filter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
class ProfileSession implements WebMvcConfigurer {
    private final SessionVersionGuard sessions;

    ProfileSession(JdbcTemplate jdbc) {
        sessions = new SessionVersionGuard(jdbc);
    }

    @Bean
    static StpLogic profileStpLogic() {
        return new StpLogic(StpUtil.TYPE) {
            @Override
            public String getTokenValueNotCut() {
                return BearerToken.read(splicingKeyJustCreatedSave(), getConfigOrGlobal().getIsReadHeader(),
                        super::getTokenValueNotCut);
            }
        };
    }

    @Bean
    static FilterRegistrationBean<Filter> profileUserContextCleanup() {
        var registration = new FilterRegistrationBean<Filter>((request, response, chain) -> {
            UserContext.clear();
            try {
                chain.doFilter(request, response);
            } finally {
                UserContext.clear();
            }
        });
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handler -> {
            Object loginId = StpUtil.getLoginIdDefaultNull();
            if (!sessions.isCurrent(loginId)) {
                throw new BizException(CommonErrorCode.UNAUTHORIZED);
            }
            UserContext.setUserId(Long.parseLong(loginId.toString()));
        })).addPathPatterns("/user/**");
    }
}
