package com.xiaohongshu.storage.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.constant.ApiConstants;
import com.xiaohongshu.storage.config.FeignFormConfig;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

@FeignClient(name = ApiConstants.SERVICE_NAME, url = "${user.storage-url:}", configuration = FeignFormConfig.class)
public interface FileFeignApi {

    String PREFIX = "/file";

    @PostMapping(value = PREFIX + "/test")
    Response<?> test();

    @PostMapping(value = PREFIX + "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<UploadedImage> uploadImage(@RequestPart("file") MultipartFile file);
}
