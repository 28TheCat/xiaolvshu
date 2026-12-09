package com.xiaohongshu.user.rpc;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.model.dto.req.FindUserByIdReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** 封装用户服务远程调用。 */
@Component
public class UserRpcService {
    private final UserFeignApi userFeignApi;

    public UserRpcService(UserFeignApi userFeignApi) {
        this.userFeignApi = userFeignApi;
    }

    /** 查询用户信息；远程响应为空或失败时返回 null。 */
    public FindUserByIdRspDTO findById(String authorization, Long userId) {
        FindUserByIdReqDTO request = new FindUserByIdReqDTO();
        request.setId(userId);

        Response<FindUserByIdRspDTO> response = userFeignApi.findById(authorization, request);
        if (Objects.isNull(response) || !response.isSuccess()) {
            return null;
        }
        return response.getData();
    }
}
