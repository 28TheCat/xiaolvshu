package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TUserRoleRel;
import com.xiaohongshu.auth.model.dataobject.TUserRoleRelExample;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TUserRoleRelMapper {
    long countByExample(TUserRoleRelExample example);

    int deleteByExample(TUserRoleRelExample example);

    int deleteByPrimaryKey(Long id);

    int insert(TUserRoleRel row);

    int insertSelective(TUserRoleRel row);

    List<TUserRoleRel> selectByExample(TUserRoleRelExample example);

    TUserRoleRel selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("row") TUserRoleRel row, @Param("example") TUserRoleRelExample example);

    int updateByExample(@Param("row") TUserRoleRel row, @Param("example") TUserRoleRelExample example);

    int updateByPrimaryKeySelective(TUserRoleRel row);

    int updateByPrimaryKey(TUserRoleRel row);
}