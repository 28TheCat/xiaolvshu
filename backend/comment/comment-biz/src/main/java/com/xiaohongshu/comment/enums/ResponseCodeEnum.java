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
    COMMENT_CONTENT_TOO_LONG("COMMENT-20002", "评论内容过长"),
    COMMENT_PUBLISH_UNAVAILABLE("COMMENT-20003", "评论发布暂不可用"),
    COMMENT_NOT_LIKED("COMMENT-20004", "您尚未点赞该评论，无法取消点赞"),
    COMMENT_ALREADY_LIKED("COMMENT-20005", "您已经点赞过该评论"),
    COMMENT_CANT_OPERATE("COMMENT-20006", "您无法操作该评论");

    /** 业务错误码。 */
    private final String errorCode;
    /** 面向调用方或终端用户的错误提示文案。 */
    private final String errorMessage;
}
