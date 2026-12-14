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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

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
            @Valid @RequestBody FindFollowingListReqVO request,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long currentUserId) {
        if (request.getUserId() == null) {
            if (currentUserId == null || currentUserId <= 0) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
            }
            request.setUserId(currentUserId);
        }
        var response = relations.findFollowingList(request);
        if (currentUserId != null && response.getData() != null) {
            response.getData().forEach(user -> setRelationshipState(user, currentUserId));
        }
        return response;
    }

    /**
     * 分页查询用户的粉丝列表。
     *
     * @param request 粉丝列表分页查询参数
     * @return 包含粉丝用户信息的分页响应
     */
    @PostMapping("/relation/fans/list")
    public com.xiaohongshu.common.response.PageResponse<com.xiaohongshu.userrelation.model.vo.FindFansUserRspVO> fansList(
            @Valid @RequestBody FindFansListReqVO request,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long currentUserId) {
        var response = relations.findFansList(request);
        if (currentUserId != null && response.getData() != null) {
            response.getData().forEach(user -> setRelationshipState(user, currentUserId));
        }
        return response;
    }

    private void setRelationshipState(com.xiaohongshu.userrelation.model.vo.FindFollowingUserRspVO user,
            Long currentUserId) {
        boolean following = relations.isFollowing(currentUserId, user.getUserId());
        boolean followedBy = relations.isFollowing(user.getUserId(), currentUserId);
        user.setIsFollowing(following);
        user.setIsMutual(following && followedBy);
        user.setButtonType(buttonType(following, followedBy));
    }

    private void setRelationshipState(com.xiaohongshu.userrelation.model.vo.FindFansUserRspVO user,
            Long currentUserId) {
        boolean following = relations.isFollowing(currentUserId, user.getUserId());
        boolean followedBy = relations.isFollowing(user.getUserId(), currentUserId);
        user.setIsFollowing(following);
        user.setIsMutual(following && followedBy);
        user.setButtonType(buttonType(following, followedBy));
    }

    private static String buttonType(boolean following, boolean followedBy) {
        return following ? (followedBy ? "mutual" : "following") : (followedBy ? "back" : "follow");
    }

    @GetMapping("/users/{userId}/follow-status")
    public Response<Map<String, Object>> followStatus(@PathVariable Long userId,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long currentUserId) {
        boolean following = currentUserId != null && relations.isFollowing(currentUserId, userId);
        boolean followedBy = currentUserId != null && relations.isFollowing(userId, currentUserId);
        String buttonType = following ? (followedBy ? "mutual" : "following") : (followedBy ? "back" : "follow");
        return Response.success(Map.of("followed", following, "isMutual", following && followedBy,
                "buttonType", buttonType));
    }

    @GetMapping("/users/{userId}/relationship-stats")
    public Response<Map<String, Long>> relationshipStats(@PathVariable Long userId) {
        return Response.success(Map.of("followingTotal", relations.countFollowing(userId.toString()),
                "fansTotal", relations.countFollowers(userId.toString())));
    }

    @GetMapping("/users/{userId}/mutual-follows")
    public com.xiaohongshu.common.response.PageResponse<com.xiaohongshu.userrelation.model.vo.FindFollowingUserRspVO> mutualFollows(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long currentUserId) {
        if (currentUserId == null || !currentUserId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只能查看自己的互相关注列表");
        }
        var response = relations.findMutualFollows(userId, pageNo);
        if (response.getData() != null) {
            response.getData().forEach(user -> {
                user.setIsFollowing(true);
                user.setIsMutual(true);
                user.setButtonType("mutual");
            });
        }
        return response;
    }

    @GetMapping("/relation/following/ids")
    public Response<List<Long>> followingIds(@RequestHeader(value = GlobalConstants.USER_ID_HEADER) Long userId,
            @RequestParam(defaultValue = "0") long offset,
            @RequestParam(defaultValue = "100") long limit) {
        if (offset < 0 || limit < 1 || limit > 100) {
            throw new IllegalArgumentException("offset 须大于等于 0，limit 须在 1 到 100 之间");
        }
        return Response.success(relations.getFollowing(userId.toString(), offset, limit).stream()
                .map(Long::valueOf).toList());
    }
}
