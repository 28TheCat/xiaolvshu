package com.xiaohongshu.userrelation.controller;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.userrelation.model.vo.FollowUserReqVO;
import com.xiaohongshu.userrelation.service.UserRelationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class FollowController {

    private final UserRelationService relations;

    public FollowController(UserRelationService relations) {
        this.relations = relations;
    }

    @PostMapping("/relation/follow")
    public Response<?> follow(@RequestHeader(GlobalConstants.USER_ID_HEADER) String followerId,
                              @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
                              @Valid @RequestBody FollowUserReqVO request) {
        relations.follow(followerId, request.getFollowUserId().toString(), authorization);
        return Response.success();
    }

    @PostMapping("/relation/unfollow")
    public Response<?> unfollow(@RequestHeader(GlobalConstants.USER_ID_HEADER) String followerId,
                                @Valid @RequestBody FollowUserReqVO request) {
        relations.unfollow(followerId, request.getFollowUserId().toString());
        return Response.success();
    }
}
