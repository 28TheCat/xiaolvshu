package com.xiaohongshu.auth.service;

/** 用户会话业务接口。 */
public interface UserSessionService {
    String login(long id, long sessionVersion);
}
