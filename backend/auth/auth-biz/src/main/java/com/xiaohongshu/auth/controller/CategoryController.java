package com.xiaohongshu.auth.controller;

import com.xiaohongshu.auth.mapper.generated.TChannelMapper;
import com.xiaohongshu.auth.model.dataobject.TChannel;
import com.xiaohongshu.common.Response;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 对外提供发现频道配置。 */
@RestController
@RequestMapping("/categories")
public class CategoryController {
    private final TChannelMapper channels;

    public CategoryController(TChannelMapper channels) {
        this.channels = channels;
    }

    /** 返回可用频道，响应字段兼容前端现有分类配置格式。 */
    @PostMapping("/list")
    public Response<List<CategoryItem>> list(@RequestBody(required = false) CategoryListRequest ignored) {
        List<CategoryItem> items = channels.selectEnabledChannels().stream()
                .filter(channel -> channel.getId() != null && channel.getName() != null && !channel.getName().isBlank())
                .map(CategoryController::toItem)
                .toList();
        return Response.success(items);
    }

    private static CategoryItem toItem(TChannel channel) {
        String stablePathKey = String.valueOf(channel.getId());
        return new CategoryItem(channel.getId(), channel.getName(), stablePathKey);
    }

    /** 当前列表无需筛选条件，保留空请求体对象以兼容 POST JSON 调用。 */
    public record CategoryListRequest() { }

    /** category_title 作为稳定路由键，避免依赖用户可编辑的频道名称。 */
    public record CategoryItem(Long id, String name, String category_title) { }
}
