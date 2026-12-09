package com.xiaohongshu.user.enums;

import com.xiaohongshu.common.BaseExceptionInterface;

public enum ResponseCodeEnum implements BaseExceptionInterface {
    /** 密码状态在更新过程中发生变化，要求用户重新登录后重试。 */
    PASSWORD_STATE_CHANGED("USER-20001", "密码状态已变更，请重新登录后重试"),
    /** 提交的新密码不符合服务端要求。 */
    INVALID_PASSWORD_FORMAT("USER-20002", "密码格式无效"),
    USER_NOT_FOUND("USER-20003", "用户不存在"),
    PHONE_ALREADY_REGISTERED("USER-20004", "手机号已注册"),
    UPLOAD_AVATAR_FAIL("USER-20005", "头像上传失败"),
    UPLOAD_BACKGROUND_IMG_FAIL("USER-20006", "背景图上传失败"),
    INVALID_PROFILE("USER-20007", "个人资料格式无效"),
    NICKNAME_ALREADY_EXISTS("USER-20008", "昵称已被使用"),
    ACCOUNT_NOT_ACTIVE("USER-20009", "账号当前状态不允许此操作"),
    PROFILE_CONFLICT("USER-20010", "个人资料已被其他操作修改，请刷新后重试");

    private final String errorCode;
    private final String errorMessage;

    ResponseCodeEnum(String errorCode, String errorMessage) {
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    @Override
    public String getErrorCode() {
        return errorCode;
    }

    @Override
    public String getErrorMessage() {
        return errorMessage;
    }
}
