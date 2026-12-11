package com.xiaohongshu.auth.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 本地非生产环境短信发送实现，仅通过日志模拟输出验证码以便本地联调与测试。
 */
@Component
@Profile("local & !prod")
class LocalSmsSender implements SmsSender {
    /** 日志记录器。 */
    private static final Logger log = LoggerFactory.getLogger(LocalSmsSender.class);

    /**
     * 模拟发送短信验证码，将脱敏手机号和验证码输出到日志。
     *
     * @param phone 接收验证码的手机号
     * @param code  待发送的短信验证码
     */
    @Override
    public void sendVerificationCode(String phone, String code) {
        // 仅本地模拟发送时记录验证码，手机号中间四位脱敏
        log.info("==> 手机号: {}****{}, 已发送验证码：【{}】", phone.substring(0, 3), phone.substring(7), code);
    }
}
