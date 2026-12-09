package com.xiaohongshu.user.mapper;

import com.xiaohongshu.user.api.UserLoginInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserLoginLookupMapper {
    Long findSessionVersion(@Param("id") long id, @Param("includeInactive") boolean includeInactive);
    UserLoginInfo findById(@Param("id") long id);
    UserLoginInfo findByPhone(@Param("phone") String phone);
}
