package com.xiaohongshu.userrelation.domain.mapper;

import com.xiaohongshu.userrelation.domain.dataobject.FollowingDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户关注关系数据访问接口。 */
public interface FollowingDOMapper {

    List<FollowingDO> selectByUserId(@Param("userId") Long userId);

    List<FollowingDO> selectPageByUserId(@Param("userId") Long userId,
                                         @Param("offset") long offset,
                                         @Param("pageSize") long pageSize);

    long countByUserId(@Param("userId") Long userId);

    List<FollowingDO> selectPageByFansUserId(@Param("userId") Long userId,
                                             @Param("offset") long offset,
                                             @Param("pageSize") long pageSize);

    long countByFansUserId(@Param("userId") Long userId);

    long countFollowingTarget(@Param("userId") Long userId, @Param("followingUserId") Long followingUserId);

    int insertFollow(FollowingDO following);

    int insertFollower(FollowingDO follower);

    int insertFollowBatch(@Param("events") List<FollowingDO> events);

    int insertFollowerBatch(@Param("events") List<FollowingDO> events);

    int deleteFollowBatch(@Param("events") List<FollowingDO> events);

    int deleteFollowerBatch(@Param("events") List<FollowingDO> events);

    int deleteFollow(@Param("userId") Long userId,
                     @Param("followingUserId") Long followingUserId);

    int deleteFollower(@Param("userId") Long userId,
                       @Param("followerUserId") Long followerUserId);
}
