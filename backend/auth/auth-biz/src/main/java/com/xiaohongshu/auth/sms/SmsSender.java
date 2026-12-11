package com.xiaohongshu.auth.sms;

/**
 * 短信发送策略接口，屏蔽不同部署环境或第三方短信渠道的具体实现差异。
 */
public interface SmsSender {
    default boolean isAvailable() {
        return true;
    }

    /**
     * 向指定手机号发送短信验证码。
     *
     * @param phone 目标手机号
     * @param code  短信验证码内容
     */
    void sendVerificationCode(String phone, String code);
}
