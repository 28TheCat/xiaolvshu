package com.xiaohongshu.user.api;

public record UpdateUserPassword(Long userId, Long expectedSessionVersion, String passwordHash) {
    @Override
    public String toString() {
        return "UpdateUserPassword[userId=" + userId + ", expectedSessionVersion=" + expectedSessionVersion + "]";
    }
}
