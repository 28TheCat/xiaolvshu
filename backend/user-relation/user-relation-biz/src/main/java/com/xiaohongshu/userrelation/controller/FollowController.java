package com.xiaohongshu.userrelation.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.userrelation.model.vo.FollowUserReqVO;
import com.xiaohongshu.userrelation.model.vo.FindFollowingListReqVO;
import com.xiaohongshu.userrelation.model.vo.FindFansListReqVO;
import com.xiaohongshu.userrelation.model.vo.UnfollowUserReqVO;
import com.xiaohongshu.userrelation.service.UserRelationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * 关注与粉丝业务统一入口控制器。
 *
 * <p>提供基于请求体与统一响应包装 {@link Response} 的关注、取关及分页列表查询接口。
 */
@RestController
public class FollowController {

    private final UserRelationService relations;

    /**
     * 构造关注控制器。
     *
     * @param relations 用户关系业务服务
     */
    public FollowController(UserRelationService relations) {
        this.relations = relations;
    }

    /**
     * 发起关注请求。
     *
     * @param followerId    请求头透传的当前登录用户 ID
     * @param authorization 请求头中的认证令牌
     * @param request       关注请求参数（包含目标用户 ID）
     * @return 统一成功响应
     */
    @PostMapping("/relation/follow")
    public Response<?> follow(@RequestHeader(GlobalConstants.USER_ID_HEADER) String followerId,
                              @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                              @Valid @RequestBody FollowUserReqVO request) {
        relations.follow(followerId, request.getFollowUserId().toString(), authorization);
        return Response.success();
    }

    /**
     * 发起取消关注请求。
     *
     * @param followerId    请求头透传的当前登录用户 ID
     * @param authorization 请求头中的认证令牌
     * @param request       取关请求参数（包含目标用户 ID）
     * @return 统一成功响应
     */
    @PostMapping("/relation/unfollow")
    public Response<?> unfollow(@RequestHeader(GlobalConstants.USER_ID_HEADER) String followerId,
                                @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                @Valid @RequestBody UnfollowUserReqVO request) {
        relations.unfollow(followerId, request.getUnfollowUserId().toString(), authorization);
        return Response.success();
    }

    /**
     * 分页查询用户的关注列表。
     *
     * @param request 关注列表分页查询参数
     * @return 包含关注用户信息的分页响应
     */
    @PostMapping("/relation/following/list")
    public com.xiaohongshu.common.response.PageResponse<com.xiaohongshu.userrelation.model.vo.FindFollowingUserRspVO> followingList(
            @Valid @RequestBody FindFollowingListReqVO request) {
        return relations.findFollowingList(request);
    }

    /**
     * 分页查询用户的粉丝列表。
     *
     * @param request 粉丝列表分页查询参数
     * @return 包含粉丝用户信息的分页响应
     */
    @PostMapping("/relation/fans/list")
    public com.xiaohongshu.common.response.PageResponse<com.xiaohongshu.userrelation.model.vo.FindFansUserRspVO> fansList(
            @Valid @RequestBody FindFansListReqVO request) {
        return relations.findFansList(request);
    }
}
