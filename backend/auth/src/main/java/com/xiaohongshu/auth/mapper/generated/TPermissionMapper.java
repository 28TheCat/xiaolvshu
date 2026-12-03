package com.xiaohongshu.auth.mapper.generated;

import com.xiaohongshu.auth.model.dataobject.TPermission;
import com.xiaohongshu.auth.model.dataobject.TPermissionExample;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface TPermissionMapper {
    long countByExample(TPermissionExample example);

    int deleteByExample(TPermissionExample example);

    int deleteByPrimaryKey(Long id);

    int insert(TPermission row);

    int insertSelective(TPermission row);

    List<TPermission> selectByExample(TPermissionExample example);

    TPermission selectByPrimaryKey(Long id);

    int updateByExampleSelective(@Param("row") TPermission row, @Param("example") TPermissionExample example);

    int updateByExample(@Param("row") TPermission row, @Param("example") TPermissionExample example);

    int updateByPrimaryKeySelective(TPermission row);

    int updateByPrimaryKey(TPermission row);
}