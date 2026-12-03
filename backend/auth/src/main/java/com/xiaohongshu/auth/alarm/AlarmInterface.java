package com.xiaohongshu.auth.alarm;

/**
 * 告警通知统一抽象接口，屏蔽邮件、短信等具体告警发送渠道的差异。
 */
public interface AlarmInterface {

    /**
     * 获取当前告警渠道类型。
     *
     * @return 告警类型配置值
     */
    String getAlarmType();

    /**
     * 发送告警信息。
     *
     * @param message 待发送的告警内容文本
     * @return 告警是否发送成功
     */
    boolean send(String message);
}
