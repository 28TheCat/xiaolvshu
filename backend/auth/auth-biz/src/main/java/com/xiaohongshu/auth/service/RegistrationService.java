package com.xiaohongshu.auth.service;

import com.xiaohongshu.user.api.UserRegistrationResult;

/** 用户注册业务接口。 */
public interface RegistrationService {
    UserRegistrationResult register(String phone, String passwordHash);

    final class RegistrationUnavailableException extends RuntimeException {
        public RegistrationUnavailableException(String message) {
            super(message);
        }
    }
}
