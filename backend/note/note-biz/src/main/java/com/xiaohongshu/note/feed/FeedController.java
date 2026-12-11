package com.xiaohongshu.note.feed;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 推荐流接口入口。 */
@RestController
@RequestMapping("/feed")
public class FeedController {
    private final FeedRecommendService feed;

    public FeedController(FeedRecommendService feed) {
        this.feed = feed;
    }

    @PostMapping("/recommend")
    public Response<FeedRecommendRsp> recommend(
            @Valid @RequestBody(required = false) FeedRecommendReq request,
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId) {
        return Response.success(feed.recommend(request == null ? new FeedRecommendReq(
                "HOME", null, 20, null, null) : request, userId));
    }
}
