package com.xiaohongshu.userrelation.rpc;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.model.dto.req.FindUserByIdReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.userrelation.enums.ResponseCodeEnum;
import feign.FeignException;
import org.springframework.stereotype.Service;

/** Encapsulates remote user service calls used by user-relation business logic. */
@Service
public class UserRpcService {

    private final UserFeignApi users;

    public UserRpcService(UserFeignApi users) {
        this.users = users;
    }

    /** Looks up a user and maps a user-service 404 to the relation-domain error. */
    public FindUserByIdRspDTO findById(String authorization, Long userId) {
        FindUserByIdReqDTO request = new FindUserByIdReqDTO();
        request.setId(userId);
        try {
            return users.findById(authorization, request).getData();
        } catch (FeignException.NotFound exception) {
            throw new BizException(ResponseCodeEnum.FOLLOW_USER_NOT_EXISTED);
        }
    }
}
