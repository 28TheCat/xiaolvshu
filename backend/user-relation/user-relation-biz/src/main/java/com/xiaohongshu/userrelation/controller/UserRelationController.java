package com.xiaohongshu.userrelation.controller;

import com.xiaohongshu.userrelation.api.constant.ApiConstants;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.userrelation.service.UserRelationService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户关系 REST 控制器（RESTful 资源风格接口）。
 *
 * <p>对外提供关注、取关以及查询指定用户关注列表、粉丝列表的 HTTP 接口。
 */
@RestController
@RequestMapping(ApiConstants.API_PREFIX + "/users")
public class UserRelationController {

    private final UserRelationService relations;

    /**
     * 构造用户关系控制器。
     *
     * @param relations 用户关系业务服务
     */
    public UserRelationController(UserRelationService relations) {
        this.relations = relations;
    }

    /**
     * 建立关注关系。
     *
     * @param followerId 发起关注的用户 ID
     * @param followedId 被关注的用户 ID
     */
    @PostMapping("/{followerId}/following/{followedId}")
    public void follow(@PathVariable String followerId, @PathVariable String followedId) {
        relations.follow(followerId, followedId);
    }

    /**
     * 解除关注关系。
     *
     * @param followerId 发起取关的用户 ID
     * @param followedId 被取关的用户 ID
     */
    @DeleteMapping("/{followerId}/following/{followedId}")
    public void unfollow(@PathVariable String followerId, @PathVariable String followedId) {
        relations.unfollow(followerId, followedId);
    }

    /**
     * 分页查询指定用户的关注列表及用户信息。
     *
     * @param userId        目标用户 ID
     * @param authorization 请求头中的认证令牌
     * @param offset        分页偏移量，默认为 0
     * @param limit         单页返回数量上限，默认为 20
     * @return 关注用户信息列表
     */
    @org.springframework.web.bind.annotation.GetMapping("/{userId}/following")
    public List<FindUserByIdRspDTO> following(@PathVariable String userId,
                                  @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                  @RequestParam(defaultValue = "0") long offset,
                                  @RequestParam(defaultValue = "20") long limit) {
        return relations.getFollowingUsers(userId, offset, limit, authorization);
    }

    /**
     * 分页查询指定用户的粉丝列表及用户信息。
     *
     * @param userId        目标用户 ID
     * @param authorization 请求头中的认证令牌
     * @param offset        分页偏移量，默认为 0
     * @param limit         单页返回数量上限，默认为 20
     * @return 粉丝用户信息列表
     */
    @org.springframework.web.bind.annotation.GetMapping("/{userId}/followers")
    public List<FindUserByIdRspDTO> followers(@PathVariable String userId,
                                  @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                                  @RequestParam(defaultValue = "0") long offset,
                                  @RequestParam(defaultValue = "20") long limit) {
        return relations.getFollowerUsers(userId, offset, limit, authorization);
    }
}
