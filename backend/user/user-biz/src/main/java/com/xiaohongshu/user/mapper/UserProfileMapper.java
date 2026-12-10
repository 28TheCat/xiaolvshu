package com.xiaohongshu.user.mapper;

import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.api.UserSummary;
import com.xiaohongshu.user.model.dto.rsp.FindUserProfileRspDTO;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserProfileMapper {
    UserProfile findById(@Param("id") long id);

    UserSummary findSummaryById(@Param("id") long id);

    FindUserProfileRspDTO findPublicProfileById(@Param("id") long id);

    List<UserSummary> findSummariesByIds(@Param("ids") List<Long> ids);

    UserProfile findByUserId(@Param("userId") String userId);

    int update(@Param("id") long id, @Param("profile") UpdateUserProfile profile,
            @Param("sex") Integer sex, @Param("birthday") LocalDate birthday);
}
