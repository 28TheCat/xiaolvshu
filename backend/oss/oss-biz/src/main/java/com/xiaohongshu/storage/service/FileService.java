package com.xiaohongshu.storage.service;

import com.xiaohongshu.storage.model.ObjectStorage;
import java.io.InputStream;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

/**
 * 通用文件存储业务接口。
 *
 * <p>定义文件上传、对象元数据查询、流式下载及删除等核心操作。
 */
public interface FileService {

    /**
     * 上传非空文件并返回生成的对象键。
     *
     * @param file 待上传的 Multipart 文件
     * @return 对象唯一标识键（UUID 字符串）
     * @throws Exception 当文件为空或底层存储写入失败时抛出
     */
    String upload(MultipartFile file) throws Exception;

    /**
     * 查询指定对象的元数据信息。
     *
     * @param key 对象唯一标识键
     * @return 对象元数据（包含大小、内容类型等）
     * @throws Exception 当对象不存在或读取元数据失败时抛出
     */
    ObjectStorage.Metadata metadata(UUID key) throws Exception;

    /**
     * 打开指定对象的下载输入流及其元数据。
     *
     * @param key 对象唯一标识键
     * @return 包含元数据与输入流的 {@link Download} 记录
     * @throws Exception 当对象不存在或打开流失败时抛出
     */
    Download open(UUID key) throws Exception;

    /**
     * 删除指定对象。
     *
     * @param key 对象唯一标识键
     * @throws Exception 当底层存储删除失败时抛出
     */
    void delete(UUID key) throws Exception;

    /**
     * 文件下载所需的元数据与输入流封装。
     *
     * @param metadata 对象元数据
     * @param stream   对象内容输入流（调用方负责关闭）
     */
    record Download(ObjectStorage.Metadata metadata, InputStream stream) {}
}
