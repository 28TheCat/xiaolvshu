package com.xiaohongshu.user.api.client;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.UserAccess;
import com.xiaohongshu.user.api.UserLoginInfo;
import com.xiaohongshu.user.api.config.FeignFormConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "user", contextId = "userLoginClient", url = "${auth.user-url:}",
        configuration = FeignFormConfig.class)
public interface UserLoginClient {
    String LOOKUP_PATH = "/internal/users/by-phone";
    String CREDENTIALS_PATH = "/internal/users/credentials";
    String SESSION_VERSION_PATH = "/internal/users/session-version";
    String ACCESS_PATH = "/internal/users/access";
    String TOKEN_HEADER = "X-User-Lookup-Token";

    @PostMapping(LOOKUP_PATH)
    Response<UserLoginInfo> findByPhone(@RequestHeader(TOKEN_HEADER) String token,
                                        @RequestBody PhoneLookup request);

    @PostMapping(CREDENTIALS_PATH)
    Response<UserLoginInfo> findById(@RequestHeader(TOKEN_HEADER) String token, @RequestBody IdLookup request);

    @PostMapping(SESSION_VERSION_PATH)
    Response<Long> findSessionVersion(@RequestHeader(TOKEN_HEADER) String token,
                                      @RequestBody VersionLookup request);

    @PostMapping(ACCESS_PATH)
    Response<UserAccess> findAccess(@RequestHeader(TOKEN_HEADER) String token, @RequestBody IdLookup request);

    record VersionLookup(long id, boolean includeInactive) {}

    record IdLookup(long id) {}

    record PhoneLookup(String phone) {}
}
