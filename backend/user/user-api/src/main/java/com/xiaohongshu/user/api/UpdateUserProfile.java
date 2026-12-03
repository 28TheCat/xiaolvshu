package com.xiaohongshu.user.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UpdateUserProfile(
        String nickname,
        String avatar,
        @JsonProperty("background_img") String backgroundImg,
        String introduction) {
    public UpdateUserProfile {
        nickname = strip(nickname);
        avatar = strip(avatar);
        backgroundImg = strip(backgroundImg);
        introduction = strip(introduction);
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }
}
