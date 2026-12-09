package com.xiaohongshu.user.registration;

import com.xiaohongshu.user.api.UserRegistrationRequest;
import com.xiaohongshu.user.api.UserRegistrationResult;

/** 用户注册业务接口。 */
public interface UserRegistrationService {
    UserRegistrationResult register(UserRegistrationRequest request);
}
