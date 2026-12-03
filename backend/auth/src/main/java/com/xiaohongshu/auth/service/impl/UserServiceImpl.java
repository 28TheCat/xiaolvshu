package com.xiaohongshu.auth.service.impl;

import com.google.common.base.Preconditions;
import com.xiaohongshu.auth.enums.LoginTypeEnum;
import com.xiaohongshu.auth.enums.ResponseCodeEnum;
import com.xiaohongshu.auth.mapper.UserMapper;
import com.xiaohongshu.auth.model.vo.user.UserLoginReqVO;
import com.xiaohongshu.auth.service.AuthRateLimiter;
import com.xiaohongshu.auth.service.UserService;
import com.xiaohongshu.auth.service.RegistrationService;
import com.xiaohongshu.auth.service.RegistrationService.RegistrationUnavailableException;
import com.xiaohongshu.auth.service.VerificationCodeService;
import com.xiaohongshu.auth.service.UserSessionService;
import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.client.UserLoginClient;
import com.xiaohongshu.user.api.UserLoginInfo;
import feign.FeignException;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户认证服务实现类。
 * <p>
 * 负责处理账号密码登录、短信验证码登录与首次自动注册流程，并整合限流校验、
 * 验证码核销、并发注册幂等兜底及会话签发。
 * </p>
 */
@Service
public class UserServiceImpl implements UserService {
    /** 用户数据访问接口 */
    private final UserMapper userMapper;
    /** 短信验证码服务 */
    private final VerificationCodeService verificationCodes;
    /** 认证请求限流器 */
    private final AuthRateLimiter rateLimiter;
    /** 新用户注册服务 */
    private final RegistrationService registrationService;
    /** 用户会话管理服务 */
    private final UserSessionService sessions;
    private final PasswordEncoder encoder;
    private final UserLoginClient userLoginClient;
    private final String userLookupToken;

    /**
     * 构造用户认证服务实例。
     *
     * @param userMapper          用户数据访问接口
     * @param verificationCodes   短信验证码服务
     * @param rateLimiter         认证请求限流器
     * @param registrationService 新用户注册服务
     * @param sessions            用户会话管理服务
     * @param encoder             密码哈希与校验器
     * @param userLoginClient     用户服务登录信息查询客户端
     * @param userLookupToken     服务间查询凭证
     */
    public UserServiceImpl(UserMapper userMapper, VerificationCodeService verificationCodes,
                           AuthRateLimiter rateLimiter, RegistrationService registrationService,
                           UserSessionService sessions, PasswordEncoder encoder, UserLoginClient userLoginClient,
                           @Value("${auth.user-login-lookup-token:}") String userLookupToken) {
        this.userMapper = userMapper;
        this.verificationCodes = verificationCodes;
        this.rateLimiter = rateLimiter;
        this.registrationService = registrationService;
        this.sessions = sessions;
        this.encoder = encoder;
        this.userLoginClient = userLoginClient;
        this.userLookupToken = userLookupToken;
    }

    /**
     * 执行手机号与密码登录校验，并在校验通过后签发登录 Token。
     *
     * @param phone    手机号
     * @param password 明文密码
     * @return 包含登录 Token 或错误信息的 HTTP 响应实体
     */
    @Override
    public ResponseEntity<Response<String>> passwordLogin(String phone, String password) {
        // 先进行密码登录限流预占，防止暴力撞库
        rateLimiter.checkPassword(phone);
        if (userLookupToken.isBlank()) {
            return userLookupUnavailable();
        }
        Response<UserLoginInfo> lookup;
        try {
            lookup = userLoginClient.findByPhone(userLookupToken, new UserLoginClient.PhoneLookup(phone));
        } catch (FeignException ex) {
            return userLookupUnavailable();
        }
        if (lookup == null || !lookup.isSuccess()) {
            return userLookupUnavailable();
        }
        var user = lookup.getData();
        if (user == null) {
            throw new BizException(ResponseCodeEnum.USER_NOT_FOUND);
        }
        String hash = user.passwordHash();
        // BCrypt 算法存在 72 字节输入上限，同时校验数据库哈希格式合法性与密码匹配结果
        if (password.getBytes(StandardCharsets.UTF_8).length > 72
                || hash == null || !hash.matches("^\\$2[aby]\\$[0-9]{2}\\$[./A-Za-z0-9]{53}$")
                || !encoder.matches(password, hash)) {
            throw new BizException(ResponseCodeEnum.PHONE_OR_PASSWORD_ERROR);
        }
        // 在数据库行锁下二次确认密码哈希未发生并发变更，并创建会话
        String token = sessions.login(user.id(), hash, true);
        if (token == null) {
            throw new BizException(ResponseCodeEnum.PHONE_OR_PASSWORD_ERROR);
        }
        return ResponseEntity.ok(Response.success(token));
    }

    private ResponseEntity<Response<String>> userLookupUnavailable() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Response.fail(
                CommonErrorCode.SYSTEM_ERROR.getErrorCode(), "用户信息查询暂不可用，请稍后重试"));
    }

    /**
     * 统一登录与注册入口，根据登录类型路由至密码登录或短信验证码登录/自动注册流程。
     *
     * @param request 登录请求参数
     * @return 包含登录 Token 或对应状态码与错误信息的 HTTP 响应实体
     * @throws BizException 当验证码校验失败时抛出业务异常
     */
    @Override
    public ResponseEntity<Response<String>> loginAndRegister(UserLoginReqVO request) {
        LoginTypeEnum loginType = LoginTypeEnum.valueOf(request.getType());
        if (loginType == null) {
            throw new BizException(ResponseCodeEnum.LOGIN_TYPE_ERROR);
        }
        if (loginType == LoginTypeEnum.PASSWORD) {
            String password = request.getPassword();
            if (password == null || password.isBlank() || password.length() > 72) {
                return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), "请输入有效密码"));
            }
            return passwordLogin(request.getPhone(), password);
        }
        String code = request.getCode();
        Preconditions.checkArgument(code != null && !code.isBlank(), "验证码不能为空");
        if (!code.matches("[0-9]{6}")) {
            return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST.getErrorCode(), "验证码格式错误"));
        }
        // 触发验证码登录限流检查，并原子消费验证码
        rateLimiter.checkCode(request.getPhone());
        if (!verificationCodes.consume(request.getPhone(), request.getCode())) {
            throw new BizException(ResponseCodeEnum.VERIFICATION_CODE_ERROR);
        }
        Long userId;
        try {
            userId = registrationService.register(request.getPhone(), null).userId();
        } catch (RegistrationUnavailableException ex) {
            return ResponseEntity.status(503).body(Response.fail(ResponseCodeEnum.REGISTRATION_OUTCOME_UNKNOWN.getErrorCode(),
                    "注册结果暂时无法确认，请重新获取验证码后尝试登录"));
        }
        if (userId == null) {
            return ResponseEntity.status(401).body(Response.fail(CommonErrorCode.UNAUTHORIZED.getErrorCode(), "账号不存在或不可用"));
        }
        String token = sessions.login(userId, null, false);
        if (token == null) {
            return ResponseEntity.status(401).body(Response.fail(CommonErrorCode.UNAUTHORIZED));
        }
        return ResponseEntity.ok(Response.success(token));
    }

}
