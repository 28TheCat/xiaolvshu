package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TChannel;

public interface TChannelMapper {
    int deleteByPrimaryKey(Long id);

    int insert(TChannel row);

    int insertSelective(TChannel row);

    TChannel selectByPrimaryKey(Long id);

    int updateByPrimaryKeySelective(TChannel row);

    int updateByPrimaryKey(TChannel row);
}