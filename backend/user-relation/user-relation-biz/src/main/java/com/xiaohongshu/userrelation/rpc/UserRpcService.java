package com.xiaohongshu.userrelation.rpc;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.model.dto.req.FindUserByIdReqDTO;
import com.xiaohongshu.user.model.dto.req.FindUsersByIdsReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.userrelation.enums.ResponseCodeEnum;
import feign.FeignException;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 用户服务远程调用（RPC）封装组件。
 *
 * <p>负责隔离 {@link UserFeignApi} 的调用细节，并将下游 HTTP 状态异常转换为用户关系域的业务异常。
 */
@Service
public class UserRpcService {

    private final UserFeignApi users;

    /**
     * 构造用户 RPC 服务封装。
     *
     * @param users 用户服务 Feign 客户端
     */
    public UserRpcService(UserFeignApi users) {
        this.users = users;
    }

    /**
     * 根据用户 ID 查询用户基础信息。
     *
     * <p>若下游用户服务返回 HTTP 404（{@link FeignException.NotFound}），则统一映射为
     * {@link ResponseCodeEnum#FOLLOW_USER_NOT_EXISTED} 业务异常。
     *
     * @param authorization 请求携带的认证令牌
     * @param userId        目标用户 ID
     * @return 用户基础信息 DTO
     * @throws BizException 当目标用户不存在时抛出
     */
    public FindUserByIdRspDTO findById(String authorization, Long userId) {
        FindUserByIdReqDTO request = new FindUserByIdReqDTO();
        request.setId(userId);
        try {
            return users.findById(authorization, request).getData();
        } catch (FeignException.NotFound exception) {
            throw new BizException(ResponseCodeEnum.FOLLOW_USER_NOT_EXISTED);
        }
    }

    /**
     * 根据用户 ID 列表批量查询用户基础信息。
     *
     * @param authorization 请求携带的认证令牌
     * @param userIds       待查询的用户 ID 集合
     * @return 匹配的用户基础信息 DTO 列表
     */
    public List<FindUserByIdRspDTO> findByIds(String authorization, List<Long> userIds) {
        return users.findByIds(authorization, new FindUsersByIdsReqDTO(userIds)).getData();
    }
}
