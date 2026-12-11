package com.xiaohongshu.note.feed;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 首页推荐流请求；排序策略由服务端管理。 */
public record FeedRecommendReq(
        @Size(max = 32) String scene,
        @Size(max = 512) String cursor,
        @Min(1) @Max(50) Integer size,
        @Size(max = 128) String seed,
        @Size(max = 200) List<@Size(max = 64) String> excludePostIds) {

    public String resolvedScene() {
        return scene == null || scene.isBlank() ? "HOME" : scene.trim().toUpperCase();
    }

    public int resolvedSize() {
        return size == null ? 20 : size;
    }
}
