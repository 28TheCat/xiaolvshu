package com.xiaohongshu.storage.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.operationlog.aspect.ApiOperationLog;
import com.xiaohongshu.storage.api.FileFeignApi;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(FileFeignApi.PREFIX)
public class TestFeignController {

    @PostMapping("/test")
    @ApiOperationLog("Feign 测试接口")
    public Response<?> test() {
        return Response.success();
    }
}
