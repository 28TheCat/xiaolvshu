package com.xiaohongshu.user.api.client;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.UserLoginInfo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "user", contextId = "userLoginClient", url = "${auth.user-url:}")
public interface UserLoginClient {
    String LOOKUP_PATH = "/internal/users/by-phone";
    String TOKEN_HEADER = "X-User-Lookup-Token";

    @PostMapping(LOOKUP_PATH)
    Response<UserLoginInfo> findByPhone(@RequestHeader(TOKEN_HEADER) String token,
                                        @RequestBody PhoneLookup request);

    record PhoneLookup(String phone) {}
}
