package com.xiaohongshu.auth.enums;

import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户登录方式枚举，用于区分系统支持的认证类型。
 */
@Getter
@AllArgsConstructor
public enum LoginTypeEnum {
    /** 短信验证码登录（未注册手机号可自动完成注册）。 */
    VERIFICATION_CODE(1),
    /** 账号密码登录。 */
    PASSWORD(2);

    /** 登录方式对应的整型编码值。 */
    private final Integer value;

    /**
     * 根据整型编码值解析对应的登录方式枚举。
     *
     * @param code 登录方式编码
     * @return 匹配的 {@link LoginTypeEnum}，若编码无效或为 {@code null} 则返回 {@code null}
     */
    public static LoginTypeEnum valueOf(Integer code) {
        // 遍历所有枚举常量，使用 Objects.equals 避免传入 null 时触发空指针异常
        for (LoginTypeEnum type : values()) {
            if (Objects.equals(code, type.getValue())) {
                return type;
            }
        }
        return null;
    }
}
