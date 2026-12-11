package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TChannelTopicRel;

public interface TChannelTopicRelMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TChannelTopicRel row);

    int insertSelective(TChannelTopicRel row);

    TChannelTopicRel selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TChannelTopicRel row);

    int updateByPrimaryKey(TChannelTopicRel row);
}