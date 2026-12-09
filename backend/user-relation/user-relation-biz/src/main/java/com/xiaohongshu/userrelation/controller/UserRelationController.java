package com.xiaohongshu.userrelation.controller;

import com.xiaohongshu.userrelation.api.constant.ApiConstants;
import com.xiaohongshu.userrelation.service.UserRelationService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiConstants.API_PREFIX + "/users")
public class UserRelationController {

    private final UserRelationService relations;

    public UserRelationController(UserRelationService relations) {
        this.relations = relations;
    }

    @PostMapping("/{followerId}/following/{followedId}")
    public void follow(@PathVariable String followerId, @PathVariable String followedId) {
        relations.follow(followerId, followedId);
    }

    @DeleteMapping("/{followerId}/following/{followedId}")
    public void unfollow(@PathVariable String followerId, @PathVariable String followedId) {
        relations.unfollow(followerId, followedId);
    }

    @org.springframework.web.bind.annotation.GetMapping("/{userId}/following")
    public List<String> following(@PathVariable String userId,
                                  @RequestParam(defaultValue = "0") long offset,
                                  @RequestParam(defaultValue = "20") long limit) {
        return relations.getFollowing(userId, offset, limit);
    }

    @org.springframework.web.bind.annotation.GetMapping("/{userId}/followers")
    public List<String> followers(@PathVariable String userId,
                                  @RequestParam(defaultValue = "0") long offset,
                                  @RequestParam(defaultValue = "20") long limit) {
        return relations.getFollowers(userId, offset, limit);
    }
}
