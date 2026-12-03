package com.xiaohongshu.comment.enums;

import com.xiaohongshu.common.BaseExceptionInterface;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 评论服务业务响应码枚举，实现公共异常接口以供 {@code BizException} 统一携带错误码与提示信息。
 */
@Getter
@AllArgsConstructor
public enum ResponseCodeEnum implements BaseExceptionInterface {
    COMMENT_NOT_FOUND("COMMENT-20000", "评论不存在"),
    COMMENT_CONTENT_EMPTY("COMMENT-20001", "评论内容不能为空"),
    COMMENT_CONTENT_TOO_LONG("COMMENT-20002", "评论内容过长");

    /** 业务错误码。 */
    private final String errorCode;
    /** 面向调用方或终端用户的错误提示文案。 */
    private final String errorMessage;
}
