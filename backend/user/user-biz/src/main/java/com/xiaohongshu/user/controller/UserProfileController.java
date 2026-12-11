package com.xiaohongshu.user.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.service.UserProfileService;
import com.xiaohongshu.user.api.CurrentUser;
import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.model.dto.req.FindUserByIdReqDTO;
import com.xiaohongshu.user.model.dto.req.FindUsersByIdsReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import com.xiaohongshu.user.model.dto.req.FindUserProfileReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserProfileRspDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/user")
public class UserProfileController {
    private final UserProfileService profiles;

    public UserProfileController(UserProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/me")
    Response<CurrentUser> me() {
        UserProfile profile = profiles.current(StpUtil.getLoginIdAsLong());
        return Response.success(new CurrentUser(profile.userId(), profile.nickname(), profile.avatar()));
    }

    @GetMapping("/profile")
    Response<UserProfile> current() {
        return Response.success(profiles.current(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/profile/{xiaohongshuId}")
    Response<UserProfile> find(@PathVariable @Size(max = 15) String xiaohongshuId) {
        return Response.success(profiles.find(StpUtil.getLoginIdAsLong(), xiaohongshuId));
    }

    @PostMapping("/findById")
    public Response<FindUserByIdRspDTO> findById(@Valid @RequestBody FindUserByIdReqDTO findUserByIdReqDTO) {
        return Response.success(profiles.findById(StpUtil.getLoginIdAsLong(), findUserByIdReqDTO.getId()));
    }

    @PostMapping("/findByIds")
    public Response<List<FindUserByIdRspDTO>> findByIds(@Valid @RequestBody FindUsersByIdsReqDTO request) {
        return Response.success(profiles.findByIds(StpUtil.getLoginIdAsLong(), request.ids()));
    }

    /** 批量返回推荐卡片公开展示所需的作者昵称和头像。 */
    @PostMapping("/feed-authors")
    public Response<List<FindUserByIdRspDTO>> findFeedAuthors(@Valid @RequestBody FindUsersByIdsReqDTO request) {
        return Response.success(profiles.findPublicSummariesByIds(request.ids()));
    }

    @PostMapping("/profile")
    public Response<FindUserProfileRspDTO> findProfile(@Valid @RequestBody FindUserProfileReqDTO request) {
        return Response.success(profiles.findPublicProfile(StpUtil.getLoginIdAsLong(), request.userId()));
    }

    @PatchMapping("/profile")
    Response<UserProfile> update(@RequestBody UpdateUserProfile request) {
        return Response.success(profiles.update(StpUtil.getLoginIdAsLong(), request));
    }

}
