package com.xiaohongshu.auth.sms;

/** 异步短信发送接口。 */
public interface AsyncSmsDispatchService {
    void send(String phone, String code, String verificationCodeKey);
}
