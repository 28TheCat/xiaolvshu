package com.xiaohongshu.user.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.service.OssRpcService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class FileFeignTestController {
    private final OssRpcService files;

    FileFeignTestController(OssRpcService files) {
        this.files = files;
    }

    @PostMapping("/user/file/test")
    Response<?> test() {
        return files.test();
    }
}
