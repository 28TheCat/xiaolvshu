package com.xiaohongshu.userrelation.domain.mapper;

import com.xiaohongshu.userrelation.domain.dataobject.FollowingDO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 用户关注关系数据访问接口。 */
public interface FollowingDOMapper {

    List<FollowingDO> selectByUserId(@Param("userId") Long userId);

    int insertFollow(FollowingDO following);

    int insertFollower(FollowingDO follower);

    int deleteFollow(@Param("userId") Long userId,
                     @Param("followingUserId") Long followingUserId);

    int deleteFollower(@Param("userId") Long userId,
                       @Param("followerUserId") Long followerUserId);
}
