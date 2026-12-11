package com.xiaohongshu.auth.controller;

import com.xiaohongshu.auth.model.vo.verificationcode.SendVerificationCodeReqVO;
import com.xiaohongshu.auth.service.VerificationCodeService;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.operationlog.aspect.ApiOperationLog;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 短信验证码控制器，负责对外提供验证码发送端点并执行发送前限流校验。
 */
@RestController
public class VerificationCodeController {
    /** 短信验证码业务服务。 */
    private final VerificationCodeService verificationCodeService;

    /** 认证接口限流器，用于防止验证码发送接口被恶意刷取。 */
    private final com.xiaohongshu.auth.service.AuthRateLimiter rateLimiter;

    /**
     * 构造短信验证码控制器。
     *
     * @param verificationCodeService 短信验证码业务服务
     * @param rateLimiter             认证接口限流器
     */
    public VerificationCodeController(VerificationCodeService verificationCodeService, com.xiaohongshu.auth.service.AuthRateLimiter rateLimiter) {
        this.verificationCodeService = verificationCodeService;
        this.rateLimiter = rateLimiter;
    }

    /**
     * 发送短信验证码。
     *
     * @param request 发送验证码请求参数，包含目标手机号
     * @return 验证码发送结果响应
     */
    @PostMapping("/verification/code/send")
    @ApiOperationLog("发送短信验证码")
    public Response<?> send(@Validated @RequestBody SendVerificationCodeReqVO request) {
        // 先执行限流频控，拦截超频请求后再进入验证码生成与下发流程
        rateLimiter.checkSend(request.getPhone());
        return verificationCodeService.send(request);
    }
}
