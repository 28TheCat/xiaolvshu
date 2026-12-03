package com.xiaohongshu.user.api.client;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.CurrentUser;
import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PatchExchange;

@HttpExchange("/user")
public interface UserProfileClient {
    @GetExchange("/me")
    Response<CurrentUser> me(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);

    @GetExchange("/profile")
    Response<UserProfile> current(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization);

    @GetExchange("/profile/{xiaohongshuId}")
    Response<UserProfile> find(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @PathVariable("xiaohongshuId") String xiaohongshuId);

    @PatchExchange(value = "/profile", contentType = "application/json")
    Response<UserProfile> update(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestBody UpdateUserProfile profile);
}
