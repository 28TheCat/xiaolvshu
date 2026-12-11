package com.xiaohongshu.storage.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.config.FeignFormConfig;
import com.xiaohongshu.storage.constant.ApiConstants;
import com.xiaohongshu.storage.dto.UploadedImage;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

/**
 * 面向其他微服务的文件上传 Feign 远程调用契约。
 */
@FeignClient(name = ApiConstants.SERVICE_NAME, url = "${user.storage-url:}", configuration = FeignFormConfig.class)
public interface FileFeignApi {

    /** 文件服务接口的基础路径前缀。 */
    String PREFIX = "/file";
    String PREPARE_COVER = "/internal/media/cover-v1";

    @PostMapping(value = PREPARE_COVER, consumes = MediaType.TEXT_PLAIN_VALUE)
    Response<String> prepareCover(@RequestBody String source);

    /**
     * 调用文件服务连通性检查接口。
     *
     * @return 统一成功响应
     */
    @PostMapping(value = PREFIX + "/test")
    Response<?> test();

    /**
     * 上传图片文件并返回可访问的存储信息。
     *
     * @param file 待上传的图片文件（multipart/form-data）
     * @return 包含图片访问地址及元数据的统一响应
     */
    @PostMapping(value = PREFIX + "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    Response<UploadedImage> uploadImage(@RequestPart("file") MultipartFile file);
}
