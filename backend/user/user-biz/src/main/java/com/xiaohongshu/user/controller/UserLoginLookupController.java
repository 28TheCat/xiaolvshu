package com.xiaohongshu.user.controller;

import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.mapper.UserLoginLookupMapper;
import com.xiaohongshu.user.api.client.UserLoginClient;
import com.xiaohongshu.user.api.UserLoginInfo;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class UserLoginLookupController {
    private final UserLoginLookupMapper users;
    private final byte[] lookupToken;

    UserLoginLookupController(UserLoginLookupMapper users,
            @Value("${user.login-lookup-token}") String lookupToken) {
        this.users = users;
        this.lookupToken = lookupToken.isBlank() ? new byte[0] : lookupToken.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping(UserLoginClient.LOOKUP_PATH)
    ResponseEntity<Response<UserLoginInfo>> findByPhone(
            @RequestHeader(value = UserLoginClient.TOKEN_HEADER, required = false) String token,
            @RequestBody UserLoginClient.PhoneLookup request) {
        if (lookupToken.length == 0 || token == null
                || !MessageDigest.isEqual(lookupToken, token.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Response.fail(CommonErrorCode.FORBIDDEN));
        }
        if (request.phone() == null || !request.phone().matches("[0-9]{11}")) {
            return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Response.success(users.findByPhone(request.phone())));
    }
}
