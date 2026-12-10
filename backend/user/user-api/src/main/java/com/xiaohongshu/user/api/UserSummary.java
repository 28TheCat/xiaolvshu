package com.xiaohongshu.user.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserSummary(long id, @JsonProperty("nickName") String nickname, String avatar, String introduction) {}
