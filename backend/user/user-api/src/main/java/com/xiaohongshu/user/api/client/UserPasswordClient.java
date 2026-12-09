package com.xiaohongshu.user.api.client;

import com.xiaohongshu.user.api.UpdateUserPassword;
import com.xiaohongshu.user.api.config.FeignFormConfig;
import com.xiaohongshu.user.constant.ApiConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "userPasswordClient", url = "${auth.user-url:}",
        configuration = FeignFormConfig.class)
public interface UserPasswordClient {
    String UPDATE_PATH = "/internal/user/password";
    String SECRET_HEADER = "X-User-Password-Secret";

    @PostMapping(UPDATE_PATH)
    void updatePassword(@RequestHeader(SECRET_HEADER) String secret, @RequestBody UpdateUserPassword request);
}
