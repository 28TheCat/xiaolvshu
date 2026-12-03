package com.xiaohongshu.auth.model.vo.verificationcode;

import jakarta.validation.constraints.NotBlank;
import com.xiaohongshu.common.validator.PhoneNumber;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 发送短信验证码请求参数 VO。
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SendVerificationCodeReqVO {
    /** 接收短信验证码的手机号 */
    @NotBlank(message = "手机号不能为空")
    @PhoneNumber
    private String phone;
}
