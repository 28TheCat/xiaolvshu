package com.xiaohongshu.storage.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.operationlog.aspect.ApiOperationLog;
import com.xiaohongshu.storage.api.FileFeignApi;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 为 Feign 客户端提供连通性测试接口。 */
@RestController
@RequestMapping(FileFeignApi.PREFIX)
public class TestFeignController {

    /** 返回成功响应，用于验证服务间调用链路。 */
    @PostMapping("/test")
    @ApiOperationLog("Feign 测试接口")
    public Response<?> test() {
        return Response.success();
    }
}
