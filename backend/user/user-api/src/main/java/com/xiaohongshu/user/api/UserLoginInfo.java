package com.xiaohongshu.user.api;

public record UserLoginInfo(long id, String phone, String passwordHash, long sessionVersion) {
    @Override
    public String toString() {
        return "UserLoginInfo[id=" + id + "]";
    }
}
