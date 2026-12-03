package com.xiaohongshu.common.alarm;

/**
 * 告警通知统一接口，定义各类告警渠道（如邮件、即时通讯工具等）的消息发送契约。
 */
public interface AlarmInterface {
    /**
     * 发送告警信息。
     *
     * @param message 告警内容
     * @return 发送成功时为 true
     */
    boolean send(String message);
}
