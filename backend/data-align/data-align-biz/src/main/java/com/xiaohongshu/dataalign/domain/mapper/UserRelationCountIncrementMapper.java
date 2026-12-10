package com.xiaohongshu.dataalign.domain.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;

/** Persists IDs affected by daily following and fans count changes. */
public interface UserRelationCountIncrementMapper {

    int insertFollowingCountChanges(@Param("tableNameSuffix") String tableNameSuffix,
                                    @Param("userIds") List<Long> userIds);

    int insertFansCountChanges(@Param("tableNameSuffix") String tableNameSuffix,
                               @Param("userIds") List<Long> userIds);
}
