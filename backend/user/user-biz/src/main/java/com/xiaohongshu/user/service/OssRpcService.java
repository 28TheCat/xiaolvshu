package com.xiaohongshu.user.service;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.storage.api.FileFeignApi;
import feign.FeignException;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Component
public class OssRpcService {
    private static final Pattern MEDIA_URL = Pattern.compile("/api/media/[0-9a-fA-F-]{36}");
    private final FileFeignApi client;

    public OssRpcService(FileFeignApi client) {
        this.client = client;
    }

    public Response<?> test() {
        try {
            return client.test();
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "对象存储服务调用失败", ex);
        }
    }

    public String uploadFile(MultipartFile file) {
        try {
            var response = client.uploadImage(file);
            if (response != null && response.isSuccess() && response.getData() != null) {
                String url = response.getData().url();
                if (url != null && MEDIA_URL.matcher(url).matches()) {
                    return url;
                }
            }
        } catch (FeignException ex) {
            switch (ex.status()) {
                case 400 -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "图片文件无效");
                case 413 -> throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "图片大小不能超过 10 MB");
                case 415 -> throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "不支持的图片格式");
                default -> throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "图片存储暂不可用", ex);
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "图片存储返回无效响应");
    }
}
