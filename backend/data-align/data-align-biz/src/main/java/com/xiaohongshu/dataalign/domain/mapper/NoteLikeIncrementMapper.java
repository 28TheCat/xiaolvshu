package com.xiaohongshu.dataalign.domain.mapper;

import org.apache.ibatis.annotations.Param;

/** Exact database checks and inserts for daily note-like alignment records. */
public interface NoteLikeIncrementMapper {
    Long selectNotePublisherId(@Param("noteId") long noteId);

    int existsNoteLikeChange(@Param("tableNameSuffix") String tableNameSuffix,
                             @Param("noteId") long noteId);

    int existsPublisherLikeChange(@Param("tableNameSuffix") String tableNameSuffix,
                                  @Param("publisherId") long publisherId);

    int insertNoteLikeChange(@Param("tableNameSuffix") String tableNameSuffix,
                             @Param("noteId") long noteId);

    int insertPublisherLikeChange(@Param("tableNameSuffix") String tableNameSuffix,
                                  @Param("publisherId") long publisherId);
}
