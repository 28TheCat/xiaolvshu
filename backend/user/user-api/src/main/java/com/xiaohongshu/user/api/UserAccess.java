package com.xiaohongshu.user.api;

import java.util.List;

public record UserAccess(List<String> roles, List<String> permissions) {}
