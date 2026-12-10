package com.xiaohongshu.count.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

/** Database operations for persisted user counters. */
@Mapper
public interface UserCountDOMapper {

    int insertOrUpdateFansTotalByUserId(@Param("userId") Long userId, @Param("count") Long count);

    int insertOrUpdateFansSnapshotByUserId(@Param("userId") Long userId, @Param("count") Long count);

    int insertOrUpdateFollowingTotalByUserId(@Param("userId") Long userId, @Param("count") Long count);

    int insertMissingUsers(@Param("userIds") List<Long> userIds);

    int applyFansDeltas(@Param("deltas") Map<Long, Long> deltas);

    int applyFollowingDeltas(@Param("deltas") Map<Long, Long> deltas);
}
