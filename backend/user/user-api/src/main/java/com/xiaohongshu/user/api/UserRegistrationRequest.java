package com.xiaohongshu.user.api;

import com.xiaohongshu.common.validator.PhoneNumber;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** A null password hash selects verification-code login with automatic registration. */
public record UserRegistrationRequest(
        @NotBlank @PhoneNumber String phone,
        @Pattern(regexp = "^\\$2[aby]\\$[0-9]{2}\\$[./A-Za-z0-9]{53}$") String passwordHash) {
}
