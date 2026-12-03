package com.xiaohongshu.user.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.service.UserProfileService;
import com.xiaohongshu.user.api.CurrentUser;
import com.xiaohongshu.user.api.UpdateUserProfile;
import com.xiaohongshu.user.api.UserProfile;
import com.xiaohongshu.user.model.vo.UpdateUserInfoReqVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    @PatchMapping("/profile")
    Response<UserProfile> update(@RequestBody UpdateUserProfile request) {
        return Response.success(profiles.update(StpUtil.getLoginIdAsLong(), request));
    }

    @PostMapping(path = "/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<Void> updateInfo(@Valid @ModelAttribute UpdateUserInfoReqVO request) {
        profiles.updateInfo(StpUtil.getLoginIdAsLong(), request);
        return Response.success();
    }

}
