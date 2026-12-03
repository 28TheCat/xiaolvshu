package com.xiaohongshu.user.registration;

import static com.xiaohongshu.user.api.client.UserRegistrationClient.REGISTER_PATH;
import static com.xiaohongshu.user.api.client.UserRegistrationClient.SECRET_HEADER;

import com.xiaohongshu.user.api.UserRegistrationRequest;
import com.xiaohongshu.user.api.UserRegistrationResult;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class UserRegistrationController {
    private final UserRegistrationService registration;
    private final byte[] secret;

    public UserRegistrationController(UserRegistrationService registration,
                                      @Value("${USER_REGISTRATION_SECRET:}") String secret) {
        this.registration = registration;
        this.secret = secret.isBlank() ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping(REGISTER_PATH)
    public UserRegistrationResult register(@RequestHeader(name = SECRET_HEADER, defaultValue = "") String providedSecret,
                                           @Valid @RequestBody UserRegistrationRequest request) {
        if (secret.length == 0 || !MessageDigest.isEqual(secret, providedSecret.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return registration.register(request);
    }
}
