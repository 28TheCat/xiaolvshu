package com.xiaohongshu.user.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.model.vo.UpdateUserInfoReqVO;
import com.xiaohongshu.user.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {
    @Resource
    private UserService userService;

    @PostMapping(path = "/update", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Response<Void> updateUserInfo(@Validated @ModelAttribute UpdateUserInfoReqVO request) {
        userService.updateUserInfo(request);
        return Response.success();
    }
}
