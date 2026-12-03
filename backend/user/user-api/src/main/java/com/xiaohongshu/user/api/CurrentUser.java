package com.xiaohongshu.user.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CurrentUser(@JsonProperty("user_id") String userId, String nickname, String avatar) {}
