package com.xiaohongshu.comment.api;

import com.xiaohongshu.comment.constant.ApiConstants;
import com.xiaohongshu.common.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 评论服务 Feign 远程调用客户端。
 *
 * <p>供微服务内部其他模块调用，提供评论发布等跨服务能力。
 */
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "commentClient", url = "${comment.url:}")
public interface CommentClient {

    /**
     * 发布评论（支持一级评论与二级回复）。
     *
     * @param request 评论发布请求参数
     * @return 统一成功响应
     */
    @PostMapping("/comment/publish")
    Response<Void> publish(@RequestBody PublishCommentRequest request);

    /** 回复指定评论。 */
    @PostMapping("/comment/reply")
    Response<Void> reply(@RequestBody ReplyCommentRequest request);
}
