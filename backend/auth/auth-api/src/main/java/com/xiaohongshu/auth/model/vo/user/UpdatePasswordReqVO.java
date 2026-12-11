package com.xiaohongshu.auth.model.vo.user;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/** 修改密码请求参数。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdatePasswordReqVO {
    @NotBlank
    @Size(max = 72)
    @ToString.Exclude
    private String oldPassword;

    @JsonAlias("password")
    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 72, message = "密码长度须为 8～72 个字符。")
    @ToString.Exclude
    private String newPassword;
}
