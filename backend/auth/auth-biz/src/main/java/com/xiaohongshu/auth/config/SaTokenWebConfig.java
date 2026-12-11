package com.xiaohongshu.auth.config;

import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.stp.StpUtil;
import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.SessionVersionGuard;
import org.springframework.context.annotation.Bean;
import com.xiaohongshu.auth.service.UserDataClient;
import com.xiaohongshu.common.PublicAuthRoutes;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token Web 拦截器与会话版本校验配置类。
 * <p>拦截所有非公开接口请求，结合数据库中的会话版本号验证登录会话是否仍然有效，并将登录用户 ID 写入线程上下文。</p>
 */
@Configuration
public class SaTokenWebConfig implements WebMvcConfigurer {
    /** 会话版本守卫，用于校验服务端会话是否已失效（如改密、强制下线）。 */
    private final SessionVersionGuard sessions;

    /**
     * 构造 Sa-Token Web 配置实例。
     *
     * @param sessions 会话版本守卫组件
     */
    public SaTokenWebConfig(SessionVersionGuard sessions) {
        this.sessions = sessions;
    }

    /**
     * 注册 {@link SessionVersionGuard} Bean，通过 {@link UserDataClient} 查询用户当前有效的会话版本。
     *
     * @param users 用户服务客户端
     * @return 会话版本守卫实例
     */
    @Bean
    static SessionVersionGuard sessionVersionGuard(UserDataClient users) {
        return new SessionVersionGuard(users::findStoredSessionVersion);
    }

    /**
     * 注册全局认证拦截器，对非白名单路由执行登录态与会话版本校验。
     *
     * @param registry Spring MVC 拦截器注册表
     */
    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new SaInterceptor(handler -> {
            HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
            // 去除应用上下文前缀后匹配公开认证路由白名单（如登录、注册、发验证码等）
            String path = request.getRequestURI().substring(request.getContextPath().length());
            if (!PublicAuthRoutes.contains(request.getMethod(), path)) {
                Object loginId = StpUtil.getLoginIdDefaultNull();
                // 确认登录会话中的版本号与服务端最新状态一致
                if (!sessions.isCurrent(loginId)) throw new BizException(CommonErrorCode.UNAUTHORIZED);
                // 将已校验通过的用户 ID 绑定到当前线程上下文，供后续业务层读取
                UserContext.setUserId(Long.parseLong(loginId.toString()));
            }
        })).addPathPatterns("/**");
    }
}
