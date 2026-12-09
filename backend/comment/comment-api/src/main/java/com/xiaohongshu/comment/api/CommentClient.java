package com.xiaohongshu.comment.api;

import com.xiaohongshu.comment.constant.ApiConstants;
import com.xiaohongshu.common.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** 评论服务的跨服务调用契约。 */
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "commentClient", url = "${comment.url:}")
public interface CommentClient {
    @PostMapping("/comment/publish")
    Response<Void> publish(@RequestBody PublishCommentRequest request);
}
