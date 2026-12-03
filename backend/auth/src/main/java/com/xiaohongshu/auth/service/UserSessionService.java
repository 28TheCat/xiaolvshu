package com.xiaohongshu.auth.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.xiaohongshu.common.SessionVersionGuard;
import com.xiaohongshu.auth.mapper.UserMapper;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserSessionService {
    private final UserMapper users;
    public UserSessionService(UserMapper users) { this.users = users; }

    /** Serialize session creation with password changes; recheck the verified hash under the lock. */
    @Transactional
    public String login(Long id, String verifiedHash, boolean passwordLogin) {
        var user = users.lockPasswordUser(id);
        if (user == null || (passwordLogin && !Objects.equals(verifiedHash, user.password()))) return null;
        StpUtil.login(id, new SaLoginParameter().setIsShare(false));
        String token = StpUtil.getTokenValue();
        SessionVersionGuard.record(token, user.sessionVersion());
        return token;
    }
}
