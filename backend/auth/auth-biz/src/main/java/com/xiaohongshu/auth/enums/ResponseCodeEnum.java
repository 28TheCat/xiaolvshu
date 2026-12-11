package com.xiaohongshu.auth.enums;

import com.xiaohongshu.common.BaseExceptionInterface;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 认证服务业务响应码枚举，实现公共异常接口以供 {@code BizException} 统一携带错误码与提示信息。
 */
@Getter
@AllArgsConstructor
public enum ResponseCodeEnum implements BaseExceptionInterface {
    /** 验证码发送过于频繁，触发冷却期限制。 */
    VERIFICATION_CODE_SEND_FREQUENTLY("AUTH-20000", "请求太频繁，请稍后再试"),
    /** 短信验证码错误或已失效。 */
    VERIFICATION_CODE_ERROR("AUTH-20001", "验证码错误"),
    LOGIN_TYPE_ERROR("AUTH-20002", "登录类型错误"),
    USER_NOT_FOUND("AUTH-20003", "该用户不存在"),
    PHONE_OR_PASSWORD_ERROR("AUTH-20004", "手机号或密码错误"),
    /** 目标手机号已完成注册。 */
    PHONE_ALREADY_REGISTERED("AUTH-20006", "手机号已注册"),
    RATE_LIMIT_EXCEEDED("AUTH-20007", "请求过于频繁，请稍后再试"),
    REGISTRATION_OUTCOME_UNKNOWN("AUTH-20008", "注册结果暂时无法确认，请先尝试登录；如未注册，请重新获取验证码后重试"),
    PASSWORD_NOT_SET("AUTH-20009", "该账号尚未设置密码，请使用验证码登录并设置密码"),
    /** 修改密码时新密码与当前密码相同。 */
    NEW_PASSWORD_SAME_AS_OLD("AUTH-20010", "新密码不能与旧密码相同"),
    SMS_UNAVAILABLE("AUTH-20011", "短信服务暂不可用");

    /** 业务错误码。 */
    private final String errorCode;
    /** 面向调用方或终端用户的错误提示文案。 */
    private final String errorMessage;
}
