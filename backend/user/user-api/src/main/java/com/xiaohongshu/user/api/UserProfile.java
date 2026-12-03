package com.xiaohongshu.user.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserProfile(
        @JsonProperty("user_id") String userId,
        String nickname,
        String avatar,
        @JsonProperty("background_img") String backgroundImg,
        String introduction) {}
