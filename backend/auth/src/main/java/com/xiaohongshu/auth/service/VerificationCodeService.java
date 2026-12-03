package com.xiaohongshu.auth.service;

import com.xiaohongshu.auth.model.vo.verificationcode.SendVerificationCodeReqVO;
import com.xiaohongshu.common.Response;

/**
 * 短信验证码服务接口，定义验证码的发送与消费核销能力。
 */
public interface VerificationCodeService {
    /**
     * 核销并消费指定手机号的短信验证码（校验通过后使验证码失效）。
     *
     * @param phone 手机号
     * @param code  用户提交的短信验证码
     * @return 核销成功返回 {@code true}，验证码不存在、不匹配或已过期返回 {@code false}
     */
    boolean consume(String phone, String code);

    /**
     * 发送短信验证码。
     *
     * @param sendVerificationCodeReqVO 验证码发送请求参数
     * @return 发送结果响应
     */
    Response<?> send(SendVerificationCodeReqVO sendVerificationCodeReqVO);
}
