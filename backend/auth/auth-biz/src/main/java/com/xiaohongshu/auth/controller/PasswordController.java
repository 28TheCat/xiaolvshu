package com.xiaohongshu.auth.controller;

import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.auth.service.UserDataClient;
import com.xiaohongshu.user.api.UserLoginInfo;
import com.xiaohongshu.auth.model.vo.user.UpdatePasswordReqVO;
import com.xiaohongshu.auth.service.AuthRateLimiter;
import com.xiaohongshu.auth.service.VerificationCodeService;
import com.xiaohongshu.auth.enums.ResponseCodeEnum;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.SessionVersionGuard;
import com.xiaohongshu.common.validator.PhoneNumber;
import com.xiaohongshu.user.api.UpdateUserPassword;
import com.xiaohongshu.user.api.client.UserPasswordClient;
import feign.FeignException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户密码管理控制器。
 * <p>验证身份后调用用户服务，按会话版本更新密码。</p>
 */
@RestController
@RequestMapping("/user/password")
public class PasswordController {
    /** 用户数据访问对象。 */
    private final UserDataClient users;
    /** 短信验证码核销服务。 */
    private final VerificationCodeService codes;
    /** 认证限流器，用于控制验证码与密码尝试频率。 */
    private final AuthRateLimiter limits;
    private final PasswordEncoder encoder;
    private final UserPasswordClient userPasswords;
    private final String passwordRpcSecret;

    /**
     * 构造密码管理控制器。
     *
     * @param users  用户服务客户端
     * @param codes  验证码服务
     * @param limits 认证限流器
     * @param encoder 密码哈希与校验器
     * @param userPasswords 用户服务密码更新客户端
     * @param passwordRpcSecret 内部调用密钥
     */
    public PasswordController(UserDataClient users, VerificationCodeService codes, AuthRateLimiter limits,
                              PasswordEncoder encoder, UserPasswordClient userPasswords,
                              @Value("${auth.user-password-rpc-secret:}") String passwordRpcSecret) {
        this.users = users;
        this.codes = codes;
        this.limits = limits;
        this.encoder = encoder;
        this.userPasswords = userPasswords;
        this.passwordRpcSecret = passwordRpcSecret;
    }

    /**
     * 首次设置密码请求载荷（适用于未设置过密码的登录用户）。
     *
     * @param code     6 位短信验证码
     * @param password 新密码（8~72 字符）
     */
    public record SetRequest(@NotBlank @Pattern(regexp = "[0-9]{6}") String code,
                             @NotBlank @Size(min = 8, max = 72, message = "密码长度须为 8～72 个字符。") String password) {}

    /**
     * 忘记密码重置请求载荷。
     *
     * @param phone    手机号
     * @param code     6 位短信验证码
     * @param password 新密码（8~72 字符）
     */
    public record ResetRequest(@NotBlank @PhoneNumber String phone,
                               @NotBlank @Pattern(regexp = "[0-9]{6}") String code,
                               @NotBlank @Size(min = 8, max = 72, message = "密码长度须为 8～72 个字符。") String password) {}

    /**
     * 为当前已登录且尚未设置密码的用户首次设置密码。
     *
     * @param request 首次设置密码请求
     * @return 设置结果：成功返回 200；密码超长返回 400；会话或验证码无效返回 401；用户已设置密码或并发冲突返回 409
     */
    @PostMapping("/set")
    public ResponseEntity<Response<Void>> set(@Valid @RequestBody SetRequest request) {
        if (!validPassword(request.password())) return badPassword();
        var user = users.findById(UserContext.requireUserId());
        if (user == null) return unauthorized();
        // 二次核对数据库会话版本号与当前 Token 版本是否一致，阻断旧会话操作
        if (!SessionVersionGuard.matchesToken(user.sessionVersion())) return unauthorized();
        limits.checkCode(user.phone());
        if (!codes.consume(user.phone(), request.code())) return unauthorized();
        // 仅允许尚无密码的账号调用 /set，已有密码应走 /change 流程
        if (user.passwordHash() != null) return conflict();
        return update(user, request.password());
    }

    /**
     * 校验旧密码后为当前已登录用户修改密码。
     *
     * @param request 修改密码请求
     * @return 修改结果：成功返回 200；新密码超长返回 400；身份或原密码校验失败返回 401；状态冲突返回 409
     */
    @PostMapping({"/update", "/change"})
    public ResponseEntity<Response<Void>> change(@Valid @RequestBody UpdatePasswordReqVO request) {
        if (!validPassword(request.getNewPassword())) return badPassword();
        var user = users.findById(UserContext.requireUserId());
        if (user == null) return unauthorized();
        if (!SessionVersionGuard.matchesToken(user.sessionVersion())) return unauthorized();
        limits.checkPassword(user.phone());
        String hash = user.passwordHash();
        // 校验原密码 UTF-8 字节长度及标准 BCrypt 哈希格式后再执行匹配
        if (request.getOldPassword().getBytes(StandardCharsets.UTF_8).length > 72 || hash == null
                || !hash.matches("^\\$2[aby]\\$[0-9]{2}\\$[./A-Za-z0-9]{53}$")
                || !encoder.matches(request.getOldPassword(), hash)) return unauthorized();
        return update(user, request.getNewPassword());
    }

    /**
     * 通过手机号与短信验证码重置密码（无需登录态）。
     *
     * @param request 重置密码请求
     * @return 重置结果：成功返回 200；新密码超长返回 400；验证码或账号无效返回 401；并发冲突返回 409
     */
    @PostMapping("/reset")
    public ResponseEntity<Response<Void>> reset(@Valid @RequestBody ResetRequest request) {
        if (!validPassword(request.password())) return badPassword();
        limits.checkCode(request.phone());
        // 先核销一次性验证码，避免先查库泄露手机号是否注册或允许重复利用验证码
        if (!codes.consume(request.phone(), request.code())) return unauthorized();
        var user = users.findByPhone(request.phone());
        if (user == null) return unauthorized();
        return update(user, request.password());
    }

    /**
     * 以 CAS 方式更新用户密码并递增会话版本。
     *
     * @param user     身份验证使用的用户密码快照
     * @param password 新的明文密码
     * @return 更新成功返回 200；若旧密码快照已发生变化则返回 409 冲突
     */
    private ResponseEntity<Response<Void>> update(UserLoginInfo user, String password) {
        var request = new UpdateUserPassword(user.id(), user.sessionVersion(), encoder.encode(password));
        try {
            userPasswords.updatePassword(passwordRpcSecret, request);
        } catch (FeignException.Conflict ex) {
            return conflict();
        } catch (FeignException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Response.fail(CommonErrorCode.SYSTEM_ERROR.getErrorCode(), "密码更新暂不可用，请稍后重试"));
        }
        return ResponseEntity.ok(Response.success());
    }

    /**
     * 校验密码 UTF-8 字节长度是否未超过 BCrypt 的 72 字节上限。
     *
     * @param password 明文密码
     * @return 在 72 字节以内返回 {@code true}，否则返回 {@code false}
     */
    private static boolean validPassword(String password) { return password.getBytes(StandardCharsets.UTF_8).length <= 72; }

    /**
     * 构造密码字节超长的 400 响应。
     *
     * @return HTTP 400 错误响应
     */
    private static ResponseEntity<Response<Void>> badPassword() { return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), "密码不能超过 72 字节")); }

    /**
     * 构造身份验证失败的 401 响应。
     *
     * @return HTTP 401 错误响应
     */
    private static ResponseEntity<Response<Void>> unauthorized() { return ResponseEntity.status(401).body(Response.fail(CommonErrorCode.UNAUTHORIZED.getErrorCode(), "身份验证失败")); }

    /**
     * 构造密码状态已变更的 409 响应。
     *
     * @return HTTP 409 错误响应
     */
    private static ResponseEntity<Response<Void>> conflict() { return ResponseEntity.status(409).body(Response.fail("AUTH-20005", "密码状态已变更，请重新验证后重试")); }
}
