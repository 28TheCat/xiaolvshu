package com.xiaohongshu.user.service;

import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.api.UserSummary;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.user.model.vo.UpdateUserInfoReqVO;

/** 用户资料业务服务。 */
public interface UserProfileService {
    UserProfile current(long userId);

    UserProfile find(long viewerId, String userId);

    UserSummary findSummary(long viewerId, long userId);

    FindUserByIdRspDTO findById(long viewerId, long userId);

    UserProfile update(long userId, UpdateUserProfile profile);

    void updateInfo(long userId, UpdateUserInfoReqVO request);
}
