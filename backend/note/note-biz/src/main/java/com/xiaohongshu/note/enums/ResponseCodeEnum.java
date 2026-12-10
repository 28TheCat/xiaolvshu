package com.xiaohongshu.note.enums;

import com.xiaohongshu.common.BaseExceptionInterface;

/** 笔记服务业务响应码。 */
public enum ResponseCodeEnum implements BaseExceptionInterface {
    NOTE_NOT_FOUND("NOTE-20000", "笔记不存在"),
    NOTE_PRIVATE("NOTE-20001", "作者已将该笔记设置为仅自己可见"),
    NOTE_TYPE_INVALID("NOTE-20002", "笔记类型无效"),
    TOPIC_INVALID("NOTE-20003", "话题无效"),
    NOTE_IMAGE_REQUIRED("NOTE-20004", "图文笔记至少需要有效的图片地址"),
    NOTE_VIDEO_URL_REQUIRED("NOTE-20005", "视频地址不能为空"),
    NOTE_UPDATE_FAILED("NOTE-20006", "笔记更新失败"),
    NOTE_DELETE_FAILED("NOTE-20007", "笔记删除失败"),
    NOTE_VISIBLE_ONLY_ME_FAILED("NOTE-20008", "笔记无法修改为仅自己可见"),
    NOTE_OPERATION_FORBIDDEN("NOTE-20009", "您无法操作该笔记"),
    NOTE_NOT_LIKED("NOTE-20010", "您未点赞该篇笔记，无法取消点赞");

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
