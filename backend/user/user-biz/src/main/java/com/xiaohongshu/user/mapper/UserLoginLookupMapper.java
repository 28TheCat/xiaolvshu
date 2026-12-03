package com.xiaohongshu.user.mapper;

import com.xiaohongshu.user.api.UserLoginInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserLoginLookupMapper {
    UserLoginInfo findByPhone(@Param("phone") String phone);
}
