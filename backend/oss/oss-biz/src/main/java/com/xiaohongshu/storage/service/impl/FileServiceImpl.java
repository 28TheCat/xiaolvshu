package com.xiaohongshu.storage.service.impl;

import com.xiaohongshu.storage.ObjectStorage;
import com.xiaohongshu.storage.service.FileService;
import com.xiaohongshu.storage.service.FileStorageService;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** 实现通用文件服务并委托对象存储门面执行持久化。 */
@Slf4j
@Service
public class FileServiceImpl implements FileService {
    private final FileStorageService storage;

    /** 注入对象存储门面。 */
    public FileServiceImpl(FileStorageService storage) {
        this.storage = storage;
    }

    /** 校验上传文件、生成 UUID 键并保存文件内容。 */
    @Override
    public String upload(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }

        String key = UUID.randomUUID().toString();
        String contentType = file.getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM_VALUE
                : file.getContentType();
        try (var input = file.getInputStream()) {
            storage.put(key, input, file.getSize(), contentType);
        }
        log.info("Stored file {}", key);
        return key;
    }

    /** 查询指定对象的元数据。 */
    @Override
    public ObjectStorage.Metadata metadata(UUID key) throws Exception {
        return storage.stat(key.toString());
    }

    /** 查询对象元数据并打开完整下载流。 */
    @Override
    public Download open(UUID key) throws Exception {
        String fileKey = key.toString();
        ObjectStorage.Metadata metadata = storage.stat(fileKey);
        return new Download(metadata, storage.open(fileKey, null));
    }

    /** 删除指定对象。 */
    @Override
    public void delete(UUID key) throws Exception {
        storage.delete(key.toString());
        log.info("Deleted file {}", key);
    }
}
