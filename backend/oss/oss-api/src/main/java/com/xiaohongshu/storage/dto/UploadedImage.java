package com.xiaohongshu.storage.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** 图片上传成功后的响应数据。 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UploadedImage(String url) {
}
