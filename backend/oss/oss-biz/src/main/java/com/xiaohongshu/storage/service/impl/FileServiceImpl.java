package com.xiaohongshu.storage.service.impl;

import com.xiaohongshu.storage.model.ObjectStorage;
import com.xiaohongshu.storage.service.FileService;
import com.xiaohongshu.storage.service.FileStorageService;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 通用文件服务默认实现。
 *
 * <p>负责上传文件的非空校验、UUID 对象键生成以及 Content-Type 兜底处理，
 * 并委托 {@link FileStorageService} 门面执行底层对象存储操作。
 */
@Slf4j
@Service
public class FileServiceImpl implements FileService {
    private final FileStorageService storage;

    /**
     * 构造通用文件服务实现。
     *
     * @param storage 对象存储门面服务
     */
    public FileServiceImpl(FileStorageService storage) {
        this.storage = storage;
    }

    /**
     * 校验上传文件非空后生成随机 UUID 对象键并持久化至对象存储。
     *
     * @param file 待上传的 Multipart 文件
     * @return 生成的 UUID 对象键字符串
     * @throws IllegalArgumentException 当 {@code file} 为 {@code null} 或内容为空时抛出
     * @throws Exception                当读取输入流或写入对象存储失败时抛出
     */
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
