package com.xiaohongshu.storage.service;

import java.io.InputStream;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

/** 定义通用对象的上传和下载业务操作。 */
public interface ObjectStorageService {
    /** 上传文件并返回生成的 UUID 对象键。 */
    String upload(MultipartFile file) throws Exception;

    InputStream download(UUID key) throws Exception;
}
    /** 根据对象键打开文件输入流；调用方负责关闭流。 */
