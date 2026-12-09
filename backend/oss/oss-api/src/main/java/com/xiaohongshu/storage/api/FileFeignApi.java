package com.xiaohongshu.storage.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.config.FeignFormConfig;
import com.xiaohongshu.storage.constant.ApiConstants;
import com.xiaohongshu.storage.dto.UploadedImage;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

/** 面向其他服务的文件上传 Feign 调用契约。 */
@FeignClient(name = ApiConstants.SERVICE_NAME, url = "${user.storage-url:}", configuration = FeignFormConfig.class)
public interface FileFeignApi {

    /** 文件服务接口的基础路径。 */
    String PREFIX = "/file";

    /** 调用文件服务连通性检查接口。 */
    @PostMapping(value = PREFIX + "/test")
    Response<?> test();

    @PostMapping(value = PREFIX + "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<UploadedImage> uploadImage(@RequestPart("file") MultipartFile file);
}
    /** 上传图片并返回可访问地址。 */
