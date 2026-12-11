package com.xiaohongshu.note.mapper;

import com.xiaohongshu.note.model.dataobject.NoteDO;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/** 笔记元数据的数据访问接口。 */
public interface NoteDOMapper {
    /** 按主键删除笔记元数据。 */
    int deleteByPrimaryKey(Long id);

    /** 插入完整笔记元数据。 */
    int insert(NoteDO row);

    /** 仅插入非空字段，适用于依赖数据库默认值的场景。 */
    int insertSelective(NoteDO row);

    /** 按主键查询笔记元数据。 */
    NoteDO selectByPrimaryKey(Long id);

    /** 根据正文 UUID 查询关联的笔记元数据。 */
    NoteDO selectByContentUuid(@Param("contentUuid") String contentUuid);

    /** 按主键游标倒序查询指定用户的非删除笔记。 */
    List<NoteDO> selectMineByCursor(@Param("creatorId") long creatorId,
            @Param("cursor") Long cursor, @Param("limit") int limit);

    /** 按主键游标倒序查询指定作者已发布的笔记。 */
    List<NoteDO> selectPublishedByCreatorCursor(@Param("creatorId") long creatorId,
            @Param("cursor") Long cursor, @Param("limit") int limit);

    /** 按主键更新非空字段。 */
    int updateByPrimaryKeySelective(NoteDO row);

    /** 更新指定笔记的可见性。 */
    int updateVisibleOnlyMe(NoteDO row);

    /** 更新笔记置顶状态，仅允许作者操作正常状态的笔记。 */
    int updateTopStatus(NoteDO row);

    /** 按主键更新全部字段。 */
    int updateByPrimaryKey(NoteDO row);
}
