package com.xiaohongshu.auth.service;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.UserAccess;
import com.xiaohongshu.user.api.UserLoginInfo;
import com.xiaohongshu.user.api.client.UserLoginClient;
import com.xiaohongshu.user.api.client.UserLoginClient.IdLookup;
import com.xiaohongshu.user.api.client.UserLoginClient.PhoneLookup;
import com.xiaohongshu.user.api.client.UserLoginClient.VersionLookup;
import feign.FeignException;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
public class UserDataClient {
    private final UserLoginClient users;
    private final String token;

    public UserDataClient(@Lazy UserLoginClient users, @Value("${auth.user-login-lookup-token:}") String token) {
        this.users = users;
        this.token = token;
    }

    public UserLoginInfo findByPhone(String phone) {
        return read(() -> users.findByPhone(token, new PhoneLookup(phone)));
    }

    public UserLoginInfo findById(long id) {
        return read(() -> users.findById(token, new IdLookup(id)));
    }

    public Long findSessionVersion(long id) {
        return read(() -> users.findSessionVersion(token, new VersionLookup(id, false)));
    }

    public Long findStoredSessionVersion(long id) {
        return read(() -> users.findSessionVersion(token, new VersionLookup(id, true)));
    }

    public UserAccess findAccess(long id) {
        var access = read(() -> users.findAccess(token, new IdLookup(id)));
        if (access == null) throw new UserDataUnavailableException();
        return access;
    }

    private <T> T read(Supplier<Response<T>> lookup) {
        if (token.isBlank()) throw new UserDataUnavailableException();
        try {
            var response = lookup.get();
            if (response == null || !response.isSuccess()) throw new UserDataUnavailableException();
            return response.getData();
        } catch (FeignException ex) {
            throw new UserDataUnavailableException(ex);
        }
    }

    public static final class UserDataUnavailableException extends RuntimeException {
        UserDataUnavailableException() {
            this(null);
        }

        UserDataUnavailableException(Throwable cause) {
            super("User data lookup failed", cause);
        }
    }
}
