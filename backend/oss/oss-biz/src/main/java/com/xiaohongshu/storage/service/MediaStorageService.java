package com.xiaohongshu.storage.service;

import com.xiaohongshu.storage.model.ObjectStorage;
import java.io.InputStream;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

/** 定义图片、视频媒体的校验、存储及读取操作。 */
public interface MediaStorageService {
    /** 校验并上传图片。 */
    UploadedMedia uploadImage(MultipartFile file) throws Exception;

    UploadedMedia uploadVideo(MultipartFile file, MultipartFile thumbnail) throws Exception;

    MediaDownload open(UUID id, String rangeHeader, boolean headRequest) throws Exception;

    /** 上传成功后的媒体对象键、访问地址及可选封面地址。 */
    record UploadedMedia(String key, String url, String coverUrl) {}

    /** 媒体读取结果及 HTTP 范围请求处理信息。 */
    record MediaDownload(
            HttpStatus status,
            ObjectStorage.Metadata metadata,
            ObjectStorage.ByteRange range,
            InputStream stream,
            boolean unsatisfiableRange) {}
}
    /** 校验并上传视频及可选封面。 */
    /** 打开媒体流，并根据请求头处理 HEAD 或字节范围读取。 */
