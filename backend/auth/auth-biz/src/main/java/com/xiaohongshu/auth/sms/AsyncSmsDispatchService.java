package com.xiaohongshu.auth.sms;

/** 异步短信发送接口。 */
public interface AsyncSmsDispatchService {
    boolean isAvailable();
    void send(String phone, String code, String verificationCodeKey);
}
