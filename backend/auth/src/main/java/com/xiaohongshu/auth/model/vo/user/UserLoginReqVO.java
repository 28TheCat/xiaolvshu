package com.xiaohongshu.auth.model.vo.user;

import com.xiaohongshu.common.validator.PhoneNumber;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户登录与注册请求参数 VO。
 * <p>
 * 支持手机号短信验证码登录（未注册时自动注册）和手机号密码登录两种认证方式。
 * </p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserLoginReqVO {
    /** 手机号 */
    @NotBlank(message = "手机号不能为空")
    @PhoneNumber
    private String phone;

    /** 短信验证码（验证码登录时必填） */
    private String code;

    /** 登录密码（密码登录时必填） */
    private String password;

    /** 登录类型：手机号验证码，或者是账号密码 */
    private Integer type;
}
