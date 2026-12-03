package com.xiaohongshu.user.api;

public record UserLoginInfo(long id, String passwordHash) {
    @Override
    public String toString() {
        return "UserLoginInfo[id=" + id + "]";
    }
}
