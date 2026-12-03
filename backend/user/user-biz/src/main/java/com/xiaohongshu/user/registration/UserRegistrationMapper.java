package com.xiaohongshu.user.registration;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserRegistrationMapper {
    record Account(Long id, boolean active) {
    }

    Account findByPhone(@Param("phone") String phone);

    void insert(@Param("number") String number, @Param("nickname") String nickname,
                @Param("phone") String phone, @Param("passwordHash") String passwordHash);

    int assignRole(@Param("userId") Long userId, @Param("roleKey") String roleKey);
}
