package com.xiaohongshu.user.controller;

import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.UserAccess;
import com.xiaohongshu.user.mapper.PermissionMapper;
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
    private final PermissionMapper permissions;
    private final byte[] lookupToken;

    UserLoginLookupController(UserLoginLookupMapper users, PermissionMapper permissions,
            @Value("${user.login-lookup-token}") String lookupToken) {
        this.users = users;
        this.permissions = permissions;
        this.lookupToken = lookupToken.isBlank() ? new byte[0] : lookupToken.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping(UserLoginClient.LOOKUP_PATH)
    ResponseEntity<Response<UserLoginInfo>> findByPhone(
            @RequestHeader(value = UserLoginClient.TOKEN_HEADER, required = false) String token,
            @RequestBody UserLoginClient.PhoneLookup request) {
        if (!authorized(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Response.fail(CommonErrorCode.FORBIDDEN));
        }
        if (request.phone() == null || !request.phone().matches("[0-9]{11}")) {
            return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST));
        }
        return noStore(users.findByPhone(request.phone()));
    }

    @PostMapping(UserLoginClient.CREDENTIALS_PATH)
    ResponseEntity<Response<UserLoginInfo>> findById(
            @RequestHeader(name = UserLoginClient.TOKEN_HEADER, defaultValue = "") String token,
            @RequestBody UserLoginClient.IdLookup request) {
        return lookupById(token, request.id(), users::findById);
    }

    @PostMapping(UserLoginClient.SESSION_VERSION_PATH)
    ResponseEntity<Response<Long>> findSessionVersion(
            @RequestHeader(name = UserLoginClient.TOKEN_HEADER, defaultValue = "") String token,
            @RequestBody UserLoginClient.VersionLookup request) {
        return lookupById(token, request.id(), id -> users.findSessionVersion(id, request.includeInactive()));
    }

    @PostMapping(UserLoginClient.ACCESS_PATH)
    ResponseEntity<Response<UserAccess>> findAccess(
            @RequestHeader(name = UserLoginClient.TOKEN_HEADER, defaultValue = "") String token,
            @RequestBody UserLoginClient.IdLookup request) {
        return lookupById(token, request.id(), id -> new UserAccess(permissions.findRoles(id), permissions.findPermissions(id)));
    }

    private boolean authorized(String token) {
        return lookupToken.length != 0 && token != null
                && MessageDigest.isEqual(lookupToken, token.getBytes(StandardCharsets.UTF_8));
    }

    private <T> ResponseEntity<Response<T>> lookupById(String token, long id,
            java.util.function.LongFunction<T> lookup) {
        if (!authorized(token)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Response.fail(CommonErrorCode.FORBIDDEN));
        }
        if (id <= 0) {
            return ResponseEntity.badRequest().body(Response.fail(CommonErrorCode.BAD_REQUEST));
        }
        return noStore(lookup.apply(id));
    }

    private static <T> ResponseEntity<Response<T>> noStore(T data) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Response.success(data));
    }
}
