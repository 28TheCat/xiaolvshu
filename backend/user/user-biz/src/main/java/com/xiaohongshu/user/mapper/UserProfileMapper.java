package com.xiaohongshu.user.mapper;

import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.api.UserSummary;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserProfileMapper {
    UserProfile findById(@Param("id") long id);

    UserSummary findSummaryById(@Param("id") long id);

    UserProfile findByUserId(@Param("userId") String userId);

    int update(@Param("id") long id, @Param("profile") UpdateUserProfile profile,
            @Param("sex") Integer sex, @Param("birthday") LocalDate birthday);
}
