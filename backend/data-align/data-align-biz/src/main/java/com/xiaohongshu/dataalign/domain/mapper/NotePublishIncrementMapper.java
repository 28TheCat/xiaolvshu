package com.xiaohongshu.dataalign.domain.mapper;

import org.apache.ibatis.annotations.Param;

/** Database operations for daily note publisher changes. */
public interface NotePublishIncrementMapper {
    int existsPublisherChange(@Param("tableNameSuffix") String tableNameSuffix,
                              @Param("userId") long userId);

    int insertPublisherChange(@Param("tableNameSuffix") String tableNameSuffix,
                              @Param("userId") long userId);
}
