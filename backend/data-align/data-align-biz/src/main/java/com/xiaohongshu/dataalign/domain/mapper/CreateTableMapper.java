package com.xiaohongshu.dataalign.domain.mapper;

import org.apache.ibatis.annotations.Param;

/** Creates daily temporary tables used by data alignment. */
public interface CreateTableMapper {

    /** Rebuilds persisted following/follower totals from the canonical t_following relation table. */
    int reconcileUserRelationCounts(@Param("shardIndex") int shardIndex,
                                    @Param("shardTotal") int shardTotal);

    /** Rebuilds persisted following totals from the canonical t_following relation table. */
    int reconcileFollowingCounts(@Param("shardIndex") int shardIndex,
                                 @Param("shardTotal") int shardTotal);

    void createDataAlignFollowingCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void createDataAlignFansCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void createDataAlignNoteCollectCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void createDataAlignUserCollectCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void createDataAlignUserLikeCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void createDataAlignNoteLikeCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void createDataAlignNotePublishCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);
}
