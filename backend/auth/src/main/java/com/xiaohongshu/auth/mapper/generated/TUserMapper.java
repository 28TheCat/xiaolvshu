package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TUser;
import com.xiaohongshu.auth.model.dataobject.TUserExample;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TUserMapper {
    long countByExample(TUserExample example);

    int deleteByExample(TUserExample example);

    int deleteByPrimaryKey(Long id);

    int insert(TUser row);

    int insertSelective(TUser row);

    List<TUser> selectByExample(TUserExample example);

    TUser selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("row") TUser row, @Param("example") TUserExample example);

    int updateByExample(@Param("row") TUser row, @Param("example") TUserExample example);

    int updateByPrimaryKeySelective(TUser row);

    int updateByPrimaryKey(TUser row);
}