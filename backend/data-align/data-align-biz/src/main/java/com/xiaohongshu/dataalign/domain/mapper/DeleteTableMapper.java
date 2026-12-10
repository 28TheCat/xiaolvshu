package com.xiaohongshu.dataalign.domain.mapper;

import org.apache.ibatis.annotations.Param;

/** Drops completed daily temporary tables used by data alignment. */
public interface DeleteTableMapper {

    void deleteDataAlignFollowingCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void deleteDataAlignFansCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void deleteDataAlignNoteCollectCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void deleteDataAlignUserCollectCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void deleteDataAlignUserLikeCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void deleteDataAlignNoteLikeCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);

    void deleteDataAlignNotePublishCountTempTable(@Param("tableNameSuffix") String tableNameSuffix);
}
