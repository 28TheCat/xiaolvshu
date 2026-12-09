package com.xiaohongshu.auth.controller;

import com.xiaohongshu.auth.enums.ResponseCodeEnum;
import com.xiaohongshu.auth.service.RegistrationService;
import com.xiaohongshu.auth.service.RegistrationService.RegistrationUnavailableException;
import com.xiaohongshu.auth.service.VerificationCodeService;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.validator.PhoneNumber;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户注册控制器。
 * <p>处理手机号 + 短信验证码 + 密码的新用户注册请求，并区分处理重复注册冲突与数据库异常兜底提示。</p>
 */
@RestController
@RequestMapping("/user")
public class RegistrationController {
    /** 日志记录器。 */
    private static final Logger log = LoggerFactory.getLogger(RegistrationController.class);
    /** 短信验证码服务。 */
    private final VerificationCodeService verificationCodes;
    /** 用户注册核心业务服务。 */
    private final RegistrationService registrationService;
    /** 认证限流器，控制验证码校验频率。 */
    private final com.xiaohongshu.auth.service.AuthRateLimiter rateLimiter;
    private final PasswordEncoder encoder;

    /**
     * 构造用户注册控制器。
     *
     * @param verificationCodes   验证码服务
     * @param registrationService 注册业务服务
     * @param rateLimiter         认证限流器
     * @param encoder             密码哈希与校验器
     */
    public RegistrationController(VerificationCodeService verificationCodes,
                                  RegistrationService registrationService,
                                  com.xiaohongshu.auth.service.AuthRateLimiter rateLimiter, PasswordEncoder encoder) {
        this.rateLimiter = rateLimiter;
        this.registrationService = registrationService;
        this.verificationCodes = verificationCodes;
        this.encoder = encoder;
    }

    /**
     * 用户注册请求载荷。
     *
     * @param phone    手机号
     * @param password 明文密码（8~72 字符）
     * @param code     6 位数字短信验证码
     */
    public record RegisterRequest(@NotBlank @PhoneNumber String phone,
            @NotBlank @Size(min = 8, max = 72, message = "密码长度须为 8～72 个字符。") String password,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code) {}

    /**
     * 注册新用户账号。
     * <p>校验密码字节长度、触发验证码限流并一次性核销验证码后落库创建用户。</p>
     *
     * @param request 注册请求参数
     * @return 注册成功返回 200；参数或验证码错误返回 400；手机号已注册返回 409；落库或事务异常返回 503
     */
    @PostMapping("/register")
    public ResponseEntity<Response<Void>> register(@Valid @RequestBody RegisterRequest request) {
        // 含多字节字符的密码可能字符数 <= 72 但 UTF-8 字节数 > 72，需显式拦截防止 BCrypt 静默截断
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), "密码不能超过 72 字节"));
        }
        rateLimiter.checkCode(request.phone());
        // 先一次性消费验证码，防止并发请求复用同一验证码多次尝试注册
        if (!verificationCodes.consume(request.phone(), request.code())) {
            return ResponseEntity.badRequest().body(Response.fail(ResponseCodeEnum.VERIFICATION_CODE_ERROR.getErrorCode(), "验证码错误或已失效"));
        }
        try {
            var result = registrationService.register(request.phone(), encoder.encode(request.password()));
            if (result.existing()) {
                return ResponseEntity.status(409).body(Response.fail(ResponseCodeEnum.PHONE_ALREADY_REGISTERED));
            }
        } catch (RegistrationUnavailableException ex) {
            log.warn("Registration RPC failed after verification code was consumed: {}", ex.getMessage());
            return ResponseEntity.status(503).body(Response.fail(ResponseCodeEnum.REGISTRATION_OUTCOME_UNKNOWN));
        }
        return ResponseEntity.ok(Response.success());
    }
}
