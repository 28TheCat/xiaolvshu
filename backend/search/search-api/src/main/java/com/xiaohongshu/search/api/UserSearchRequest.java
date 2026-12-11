package com.xiaohongshu.search.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/** 用户搜索请求参数。 */
public record UserSearchRequest(
        @NotBlank String q,
        @Positive Integer page,
        @Positive Integer size) {

    /** 返回生效的页码，未传时默认 1。 */
    public int resolvePage() {
        return page == null ? 1 : page;
    }

    /** 返回生效的每页大小，未传时默认 20。 */
    public int resolveSize() {
        return size == null ? 20 : size;
    }
}
