package com.xiaohongshu.user.model.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.multipart.MultipartFile;

public record UpdateUserInfoReqVO(
        MultipartFile avatar,
        String nickname,
        @Min(0) @Max(2) Integer sex,
        @PastOrPresent @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate birthday,
        String introduction,
        MultipartFile backgroundImg) {
    public UpdateUserInfoReqVO {
        nickname = nickname == null ? null : nickname.strip();
        introduction = introduction == null ? null : introduction.strip();
    }
}
