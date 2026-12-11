package com.xiaohongshu.auth.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.enums.SaLogoutRange;
import com.xiaohongshu.auth.service.UserService;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.SessionVersionGuard;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户登录与会话状态控制器。
 * <p>提供登录页面资源访问、手机号密码登录、退出登录以及登录态检查接口。</p>
 */
@RestController
@RequestMapping("/user")
public class LoginController {
    private final UserService userService;
    private final SessionVersionGuard sessionVersions;

    public LoginController(UserService userService, SessionVersionGuard sessionVersions) {
        this.userService = userService;
        this.sessionVersions = sessionVersions;
    }

    /**
     * 账号密码登录请求载荷。
     *
     * @param phone    11 位手机号
     * @param password 明文密码（最长 72 字符，受 BCrypt 截断限制约束）
     */
    public record LoginRequest(@NotBlank @Pattern(regexp = "[0-9]{11}") String phone,
                               @NotBlank @Size(max = 72) String password) {}

    /**
     * 返回内置静态登录页 HTML 资源。
     *
     * @return 登录页面静态资源
     */
    @GetMapping(value = "/doLogin", produces = MediaType.TEXT_HTML_VALUE)
    public Resource loginPage() {
        return new ClassPathResource("static/login.html");
    }

    /**
     * 使用手机号和密码执行登录认证。
     * <p>先触发手机号维度的密码校验限流，再校验 BCrypt 哈希格式与口令匹配，成功后签发会话 Token。</p>
     *
     * @param request 登录请求参数
     * @return 认证成功返回 200 及 Token 字符串，账号查找或密码校验失败返回 401 及对应业务错误码
     */
    @PostMapping(path = "/doLogin", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Response<String>> loginJson(@Valid @RequestBody LoginRequest request) {
        return passwordLogin(request);
    }

    @PostMapping(path = "/doLogin", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Response<String>> loginForm(@Valid @ModelAttribute LoginRequest request) {
        return passwordLogin(request);
    }

    private ResponseEntity<Response<String>> passwordLogin(LoginRequest request) {
        return userService.passwordLogin(request.phone(), request.password());
    }

    /**
     * 注销当前登录会话。
     *
     * @return 注销结果（恒为 {@code true}）
     */
    @PostMapping("/logout")
    public Response<Boolean> logout() {
        var logout = StpUtil.getStpLogic().createSaLogoutParameter()
                .setRange(SaLogoutRange.TOKEN)
                .setIsKeepTokenSession(false);
        StpUtil.logout(logout);
        return Response.success(true);
    }

    /**
     * 检查当前请求是否处于有效的登录会话中。
     *
     * @return 当前会话有效返回 {@code true}，否则返回 {@code false}
     */
    @GetMapping("/isLogin")
    public ResponseEntity<Response<Boolean>> isLogin() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Response.success(sessionVersions.isCurrent()));
    }
}
