package com.xiaohongshu.user.api.client;

import com.xiaohongshu.user.api.UserRegistrationRequest;
import com.xiaohongshu.user.api.UserRegistrationResult;
import com.xiaohongshu.user.api.config.FeignFormConfig;
import com.xiaohongshu.user.constant.ApiConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "userRegistration", url = "${auth.user-url:}",
        configuration = FeignFormConfig.class)
public interface UserRegistrationClient {
    String REGISTER_PATH = "/internal/user/registration";
    String SECRET_HEADER = "X-User-Registration-Secret";

    @PostMapping(REGISTER_PATH)
    UserRegistrationResult register(@RequestHeader(SECRET_HEADER) String secret,
                                    @RequestBody UserRegistrationRequest request);
}
