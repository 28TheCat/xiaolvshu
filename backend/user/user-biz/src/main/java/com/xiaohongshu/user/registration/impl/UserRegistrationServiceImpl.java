package com.xiaohongshu.user.registration.impl;

import com.xiaohongshu.user.api.UserRegistrationRequest;
import com.xiaohongshu.user.api.UserRegistrationResult;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import com.xiaohongshu.user.registration.UserRegistrationService;
import com.xiaohongshu.user.registration.UserRegistrationMapper;
import com.xiaohongshu.user.registration.XiaohongshuIdGenerator;

@Service
public class UserRegistrationServiceImpl implements UserRegistrationService {
    private static final Logger log = LoggerFactory.getLogger(UserRegistrationService.class);
    private static final String DEFAULT_ROLE = "normal_user";

    private final UserRegistrationMapper users;
    private final XiaohongshuIdGenerator numbers;
    private final StringRedisTemplate redis;
    private final TransactionTemplate transaction;

    public UserRegistrationServiceImpl(UserRegistrationMapper users, XiaohongshuIdGenerator numbers,
                                   StringRedisTemplate redis, PlatformTransactionManager transactionManager) {
        this.users = users;
        this.numbers = numbers;
        this.redis = redis;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public UserRegistrationResult register(UserRegistrationRequest request) {
        var existing = users.findByPhone(request.phone());
        if (existing != null) {
            return existingAccount(existing);
        }

        Long userId;
        try {
            userId = transaction.execute(status -> createUser(request));
        } catch (DuplicateKeyException ex) {
            // Read after rollback so a concurrent registration is visible on MySQL.
            var concurrent = users.findByPhone(request.phone());
            if (concurrent == null) {
                throw ex;
            }
            return existingAccount(concurrent);
        }

        try {
            redis.opsForValue().set("user:roles:" + userId, DEFAULT_ROLE, Duration.ofMinutes(5));
        } catch (RuntimeException ex) {
            log.warn("Could not cache roles for user {}", userId, ex);
        }
        return new UserRegistrationResult(userId, false);
    }

    private Long createUser(UserRegistrationRequest request) {
        String number = numbers.nextId();
        users.insert(number, "小红薯" + number, request.phone(), request.passwordHash());
        var user = users.findByPhone(request.phone());
        if (user == null || !user.active()) {
            throw new IllegalStateException("Registered user is unavailable");
        }
        if (users.assignRole(user.id(), DEFAULT_ROLE) != 1) {
            throw new IllegalStateException("Default user role is missing or unavailable");
        }
        return user.id();
    }

    private UserRegistrationResult existingAccount(UserRegistrationMapper.Account account) {
        return new UserRegistrationResult(account.active() ? account.id() : null, true);
    }
}
