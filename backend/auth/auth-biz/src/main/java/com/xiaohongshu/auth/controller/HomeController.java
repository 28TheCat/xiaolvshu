package com.xiaohongshu.auth.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证服务根路径健康检查控制器。
 */
@RestController
public class HomeController {
    /**
     * 处理根路径 GET 请求，用于探活并返回服务运行状态文本。
     *
     * @return 服务运行状态提示字符串
     */
    @GetMapping(value = "/", produces = "text/plain;charset=UTF-8")
    public String home() {
        return "认证服务运行中";
    }
}
