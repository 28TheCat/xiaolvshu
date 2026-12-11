package com.xiaohongshu.note.feed;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/posts")
public class FollowingFeedController {
    private final FeedRecommendService feed;

    public FollowingFeedController(FeedRecommendService feed) {
        this.feed = feed;
    }

    @GetMapping("/following")
    public Response<FollowingFeedPage> following(
            @RequestHeader(value = GlobalConstants.USER_ID_HEADER, required = false) Long userId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return Response.success(feed.following(userId, page, limit));
    }
}
