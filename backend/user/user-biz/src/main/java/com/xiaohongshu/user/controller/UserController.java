package com.xiaohongshu.user.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.operationlog.aspect.ApiOperationLog;
import com.xiaohongshu.user.dto.req.UpdateUserPasswordReqDTO;
import com.xiaohongshu.user.service.UserService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
@Slf4j
public class UserController {
    @Resource
    private UserService userService;

    @PostMapping("/password/update")
    @ApiOperationLog(value = "密码更新", logResult = false)
    public ResponseEntity<Response<Void>> updatePassword(
            @Validated @RequestBody UpdateUserPasswordReqDTO request) {
        return userService.updatePassword(request);
    }
}
