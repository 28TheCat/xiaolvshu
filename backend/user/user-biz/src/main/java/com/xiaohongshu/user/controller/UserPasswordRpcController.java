package com.xiaohongshu.user.controller;

import com.xiaohongshu.user.mapper.UserPasswordMapper;
import com.xiaohongshu.user.api.UpdateUserPassword;
import com.xiaohongshu.user.api.client.UserPasswordClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
class UserPasswordRpcController {
    private static final Pattern BCRYPT_HASH = Pattern.compile("^\\$2[aby]\\$[0-9]{2}\\$[./A-Za-z0-9]{53}$");

    private final UserPasswordMapper passwords;
    private final byte[] secret;

    UserPasswordRpcController(UserPasswordMapper passwords, @Value("${user.password-rpc-secret:}") String secret) {
        this.passwords = passwords;
        this.secret = secret.isBlank() ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping(UserPasswordClient.UPDATE_PATH)
    ResponseEntity<Void> updatePassword(
            @RequestHeader(name = UserPasswordClient.SECRET_HEADER, defaultValue = "") String providedSecret,
            @RequestBody UpdateUserPassword request) {
        if (secret.length == 0 || !MessageDigest.isEqual(secret, providedSecret.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        if (request.userId() == null || request.userId() <= 0
                || request.expectedSessionVersion() == null || request.expectedSessionVersion() < 0
                || request.passwordHash() == null || !BCRYPT_HASH.matcher(request.passwordHash()).matches()) {
            return ResponseEntity.badRequest().build();
        }
        if (passwords.updatePassword(request) != 1) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        return ResponseEntity.noContent().build();
    }
}
