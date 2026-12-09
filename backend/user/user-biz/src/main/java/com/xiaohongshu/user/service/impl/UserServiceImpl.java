package com.xiaohongshu.user.service.impl;

import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.user.model.vo.UpdateUserInfoReqVO;
import com.xiaohongshu.user.service.UserProfileService;
import com.xiaohongshu.user.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {
    private final UserProfileService profiles;

    public UserServiceImpl(UserProfileService profiles) {
        this.profiles = profiles;
    }

    @Override
    public void updateUserInfo(UpdateUserInfoReqVO request) {
        profiles.updateInfo(UserContext.requireUserId(), request);
    }
}
