package com.xiaohongshu.dataalign.domain.mapper;

import org.apache.ibatis.annotations.Param;
import com.xiaohongshu.dataalign.domain.data.UserFollowingCountDO;
import java.util.List;

/** Data access for rebuilding persisted user counters from their source tables. */
public interface UserCountMapper {

    /** Rebuilds following totals for the users assigned to one XXL-JOB shard. */
    int reconcileFollowingCounts(@Param("shardIndex") int shardIndex,
                                 @Param("shardTotal") int shardTotal);

    List<String> listRelationCountTableSuffixes(@Param("fans") boolean fans,
            @Param("fromDate") String fromDate, @Param("throughDate") String throughDate);

    List<UserFollowingCountDO> lockRelationCountTempBatch(@Param("fans") boolean fans,
            @Param("tableNameSuffix") String tableNameSuffix, @Param("limit") int limit);

    List<UserFollowingCountDO> countRelationsForUsers(@Param("fans") boolean fans,
            @Param("userIds") List<Long> userIds);

    int upsertRelationCounts(@Param("fans") boolean fans, @Param("counts") List<UserFollowingCountDO> counts);

    int deleteRelationCountTempBatch(@Param("fans") boolean fans,
            @Param("tableNameSuffix") String tableNameSuffix, @Param("ids") List<Long> ids);
}
