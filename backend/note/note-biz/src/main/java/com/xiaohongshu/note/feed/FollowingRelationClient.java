package com.xiaohongshu.note.feed;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-relation")
public interface FollowingRelationClient {
    @GetMapping("/relation/following/ids")
    Response<List<Long>> followingIds(
            @RequestHeader(GlobalConstants.USER_ID_HEADER) Long userId,
            @RequestParam("offset") long offset,
            @RequestParam("limit") long limit);

    @GetMapping("/users/{userId}/relationship-stats")
    Response<java.util.Map<String, Long>> relationshipStats(@PathVariable("userId") Long userId);
}
