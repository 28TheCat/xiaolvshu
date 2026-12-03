package com.xiaohongshu.user.mapper;

import com.xiaohongshu.user.api.UpdateUserPassword;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserPasswordMapper {
    int updatePassword(UpdateUserPassword request);
}
