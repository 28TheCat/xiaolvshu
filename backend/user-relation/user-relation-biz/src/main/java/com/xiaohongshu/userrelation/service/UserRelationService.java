package com.xiaohongshu.userrelation.service;

import java.util.List;

/** 用户关系业务接口。 */
public interface UserRelationService {
    /** Legacy service endpoint used by internal callers. */
    void follow(String followerId, String followedId);

    void follow(String followerId, String followedId, String authorization);

    void unfollow(String followerId, String followedId);

    List<String> getFollowing(String userId, long offset, long limit);

    List<String> getFollowers(String userId, long offset, long limit);
}
