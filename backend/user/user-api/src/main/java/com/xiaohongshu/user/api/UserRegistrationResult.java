package com.xiaohongshu.user.api;

/** An existing disabled or deleted account has no login user ID. */
public record UserRegistrationResult(Long userId, boolean existing) {
}
