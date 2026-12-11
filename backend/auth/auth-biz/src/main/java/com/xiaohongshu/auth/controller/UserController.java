package com.xiaohongshu.auth.controller;

import com.xiaohongshu.auth.model.vo.user.UserLoginReqVO;
import com.xiaohongshu.auth.service.UserService;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.operationlog.aspect.ApiOperationLog;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户认证控制器，负责处理用户登录及新用户自动注册请求。
 */
@RestController
public class UserController {
    /** 用户认证核心业务服务。 */
    private final UserService userService;

    /**
     * 构造用户认证控制器。
     *
     * @param userService 用户认证核心业务服务
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 用户登录或自动注册接口（支持短信验证码登录与密码登录）。
     *
     * @param request 登录请求参数，包含账号标识、登录方式及对应凭证
     * @return 包含登录凭证（Token）或认证状态的统一响应实体
     */
    @PostMapping("/login")
    @ApiOperationLog(value = "用户登录/注册", logResult = false)
    public ResponseEntity<Response<String>> loginAndRegister(@Validated @RequestBody UserLoginReqVO request) {
        return userService.loginAndRegister(request);
    }
}

