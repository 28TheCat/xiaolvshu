package com.xiaohongshu.storage.service;

import com.xiaohongshu.storage.ObjectStorage;
import java.io.InputStream;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

/** 定义通用文件的上传、元数据读取、下载和删除操作。 */
public interface FileService {
    /** 上传非空文件并返回对象键。 */
    String upload(MultipartFile file) throws Exception;

    ObjectStorage.Metadata metadata(UUID key) throws Exception;

    Download open(UUID key) throws Exception;

    void delete(UUID key) throws Exception;

    /** 文件下载所需的元数据和输入流。 */
    record Download(ObjectStorage.Metadata metadata, InputStream stream) {}
}
    /** 查询对象元数据。 */
    /** 打开对象下载流及其元数据。 */
    /** 删除指定对象。 */
