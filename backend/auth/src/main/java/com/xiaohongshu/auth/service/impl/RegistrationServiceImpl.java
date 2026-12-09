package com.xiaohongshu.auth.service.impl;

import com.xiaohongshu.user.api.client.UserRegistrationClient;
import com.xiaohongshu.user.api.UserRegistrationRequest;
import com.xiaohongshu.user.api.UserRegistrationResult;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.xiaohongshu.auth.service.RegistrationService;
import com.xiaohongshu.auth.service.RegistrationService.RegistrationUnavailableException;

@Service
public class RegistrationServiceImpl implements RegistrationService {
    private final UserRegistrationClient users;
    private final String secret;

    public RegistrationServiceImpl(UserRegistrationClient users,
                               @Value("${USER_REGISTRATION_SECRET:}") String secret) {
        this.users = users;
        this.secret = secret;
    }

    @Override
    public UserRegistrationResult register(String phone, String passwordHash) {
        try {
            var result = users.register(secret, new UserRegistrationRequest(phone, passwordHash));
            if (result == null || (!result.existing() && result.userId() == null)) {
                throw new RegistrationUnavailableException("Invalid response from user registration");
            }
            return result;
        } catch (FeignException.InternalServerError ex) {
            throw new RegistrationUnavailableException("User service failed to register the user");
        } catch (FeignException ex) {
            throw new RegistrationUnavailableException("User registration RPC failed with status " + ex.status());
        }
    }

}
