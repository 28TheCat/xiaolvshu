package com.xiaohongshu.auth.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import com.xiaohongshu.common.SessionVersionGuard;
import com.xiaohongshu.auth.service.UserSessionService;
import org.springframework.stereotype.Service;

@Service
public class UserSessionServiceImpl implements UserSessionService {
    @Override
    public String login(long id, long sessionVersion) {
        StpUtil.login(id, new SaLoginParameter().setIsShare(false));
        String token = StpUtil.getTokenValue();
        SessionVersionGuard.record(token, sessionVersion);
        return token;
    }
}
