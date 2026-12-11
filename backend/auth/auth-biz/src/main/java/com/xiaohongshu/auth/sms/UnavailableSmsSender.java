package com.xiaohongshu.auth.sms;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 非本地环境或生产环境尚未接入真实短信服务商时的兜底占位实现，显式阻断发送以防静默失败。
 */
@Component
@Profile("!local | prod")
class UnavailableSmsSender implements SmsSender {
    @Override
    public boolean isAvailable() {
        return false;
    }

    /**
     * 拒绝发送短信验证码并抛出未配置异常。
     *
     * @param phone 目标手机号
     * @param code  短信验证码内容
     * @throws IllegalStateException 始终抛出，提示短信服务商尚未配置
     */
    @Override
    public void sendVerificationCode(String phone, String code) {
        throw new IllegalStateException("SMS provider is not configured");
    }
}
