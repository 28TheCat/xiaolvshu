package com.xiaohongshu.storage.strategy;

/** 用于选择文件处理策略的稳定类型标识。 */
public final class FileProcessingTypes {
    /** 通用二进制文件处理类型。 */
    public static final String BINARY = "binary";
    /** 图片文件处理类型。 */
    public static final String IMAGE = "image";
    /** 视频文件处理类型。 */
    public static final String VIDEO = "video";

    /** 禁止实例化常量类。 */
    private FileProcessingTypes() {}
}
