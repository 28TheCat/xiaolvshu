package com.xiaohongshu.user.service;

import com.xiaohongshu.user.model.vo.UpdateUserInfoReqVO;

public interface UserService {
    /** 更新当前登录用户的个人信息。 */
    void updateUserInfo(UpdateUserInfoReqVO request);
}
