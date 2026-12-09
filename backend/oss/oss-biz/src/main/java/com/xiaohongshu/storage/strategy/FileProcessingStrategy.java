package com.xiaohongshu.storage.strategy;

import java.io.IOException;
import org.springframework.web.multipart.MultipartFile;

/** 定义特定文件类别的识别和上传校验策略。 */
public interface FileProcessingStrategy {
    /** 返回策略注册时使用的类型标识。 */
    String type();

    /** 校验上传文件，并返回应保存的 MIME 类型。 */
    String validate(MultipartFile file) throws IOException;
}
