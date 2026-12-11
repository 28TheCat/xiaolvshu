package com.xiaohongshu.userrelation.service;

import java.util.List;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.common.response.PageResponse;
import com.xiaohongshu.userrelation.model.vo.FindFollowingListReqVO;
import com.xiaohongshu.userrelation.model.vo.FindFollowingUserRspVO;
import com.xiaohongshu.userrelation.model.vo.FindFansListReqVO;
import com.xiaohongshu.userrelation.model.vo.FindFansUserRspVO;

/**
 * 用户关系业务接口。
 *
 * <p>提供关注、取关、关注列表/粉丝列表查询、关注数统计及关联用户信息聚合等核心能力。
 */
public interface UserRelationService {

    /**
     * 关注指定用户（内部调用兼容接口，无鉴权上下文）。
     *
     * @param followerId 发起关注的用户 ID
     * @param followedId 被关注的用户 ID
     */
    void follow(String followerId, String followedId);

    /**
     * 关注指定用户。
     *
     * @param followerId    发起关注的用户 ID
     * @param followedId    被关注的用户 ID
     * @param authorization 请求携带的认证令牌（用于下游 RPC 鉴权）
     */
    void follow(String followerId, String followedId, String authorization);

    /**
     * 取消关注指定用户（内部调用兼容接口，无鉴权上下文）。
     *
     * @param followerId 发起取关的用户 ID
     * @param followedId 被取关的用户 ID
     */
    void unfollow(String followerId, String followedId);

    /**
     * 取消关注指定用户。
     *
     * @param followerId    发起取关的用户 ID
     * @param followedId    被取关的用户 ID
     * @param authorization 请求携带的认证令牌（用于下游 RPC 鉴权）
     */
    void unfollow(String followerId, String followedId, String authorization);

    /**
     * 分页获取指定用户的关注用户 ID 列表。
     *
     * @param userId 目标用户 ID
     * @param offset 偏移量（从 0 开始）
     * @param limit  单页最大返回数量
     * @return 关注用户 ID 列表，按关注时间或业务规则排序
     */
    List<String> getFollowing(String userId, long offset, long limit);

    /**
     * 分页获取指定用户的粉丝用户 ID 列表。
     *
     * @param userId 目标用户 ID
     * @param offset 偏移量（从 0 开始）
     * @param limit  单页最大返回数量
     * @return 粉丝用户 ID 列表，按关注时间或业务规则排序
     */
    List<String> getFollowers(String userId, long offset, long limit);

    /**
     * 分页获取指定用户的关注列表及用户基础信息。
     *
     * @param userId        目标用户 ID
     * @param offset        偏移量（从 0 开始）
     * @param limit         单页最大返回数量
     * @param authorization 请求携带的认证令牌（用于批量查询用户服务）
     * @return 关注用户信息列表
     */
    List<FindUserByIdRspDTO> getFollowingUsers(String userId, long offset, long limit, String authorization);

    /**
     * 分页获取指定用户的粉丝列表及用户基础信息。
     *
     * @param userId        目标用户 ID
     * @param offset        偏移量（从 0 开始）
     * @param limit         单页最大返回数量
     * @param authorization 请求携带的认证令牌（用于批量查询用户服务）
     * @return 粉丝用户信息列表
     */
    List<FindUserByIdRspDTO> getFollowerUsers(String userId, long offset, long limit, String authorization);

    /**
     * 统计指定用户的关注总数。
     *
     * @param userId 目标用户 ID
     * @return 当前关注的用户数量
     */
    long countFollowing(String userId);

    /**
     * 根据用户 ID 集合批量查询用户基础信息。
     *
     * @param authorization 请求携带的认证令牌
     * @param userIds       待查询的用户 ID 列表
     * @return 匹配的用户基础信息列表
     */
    List<FindUserByIdRspDTO> findUsersByIds(String authorization, List<Long> userIds);

    /**
     * 分页查询用户的关注列表（标准分页响应结构）。
     *
     * @param request 关注列表分页查询请求参数
     * @return 包含关注用户视图对象的分页结果
     */
    PageResponse<FindFollowingUserRspVO> findFollowingList(FindFollowingListReqVO request);

    /**
     * 分页查询用户的粉丝列表（标准分页响应结构）。
     *
     * @param request 粉丝列表分页查询请求参数
     * @return 包含粉丝用户视图对象的分页结果
     */
    PageResponse<FindFansUserRspVO> findFansList(FindFansListReqVO request);

    boolean isFollowing(Long userId, Long targetUserId);

    long countFollowers(String userId);

    PageResponse<FindFollowingUserRspVO> findMutualFollows(Long userId, long pageNo);
}
