package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TRolePermissionRel;
import com.xiaohongshu.auth.model.dataobject.TRolePermissionRelExample;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TRolePermissionRelMapper {
    long countByExample(TRolePermissionRelExample example);

    int deleteByExample(TRolePermissionRelExample example);

    int deleteByPrimaryKey(Long id);

    int insert(TRolePermissionRel row);

    int insertSelective(TRolePermissionRel row);

    List<TRolePermissionRel> selectByExample(TRolePermissionRelExample example);

    TRolePermissionRel selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("row") TRolePermissionRel row, @Param("example") TRolePermissionRelExample example);

    int updateByExample(@Param("row") TRolePermissionRel row, @Param("example") TRolePermissionRelExample example);

    int updateByPrimaryKeySelective(TRolePermissionRel row);

    int updateByPrimaryKey(TRolePermissionRel row);
}