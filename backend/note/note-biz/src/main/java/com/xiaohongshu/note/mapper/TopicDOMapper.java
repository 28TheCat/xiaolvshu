package com.xiaohongshu.note.mapper;

import com.xiaohongshu.note.model.dataobject.TopicDO;

/** 笔记话题的数据访问接口。 */
public interface TopicDOMapper {
    /** 按主键删除话题。 */
    int deleteByPrimaryKey(Long id);

    /** 插入完整话题记录。 */
    int insert(TopicDO row);

    /** 仅插入非空字段。 */
    int insertSelective(TopicDO row);

    /** 按主键查询话题。 */
    TopicDO selectByPrimaryKey(Long id);

    /** 按主键查询话题名称。 */
    String selectNameByPrimaryKey(Long id);

    /** 按主键更新非空字段。 */
    int updateByPrimaryKeySelective(TopicDO row);

    /** 按主键更新全部字段。 */
    int updateByPrimaryKey(TopicDO row);
}
