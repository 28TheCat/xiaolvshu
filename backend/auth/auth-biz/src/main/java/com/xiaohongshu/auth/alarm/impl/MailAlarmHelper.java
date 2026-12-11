package com.xiaohongshu.auth.alarm.impl;

import com.xiaohongshu.auth.alarm.AlarmInterface;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 邮件告警助手实现类，用于在系统异常时通过邮件渠道发送告警通知。
 */
public class MailAlarmHelper implements AlarmInterface {
    /** 邮件告警日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(MailAlarmHelper.class);

    @Override
    public String getAlarmType() {
        return "mail";
    }

    /**
     * 发送邮件告警消息。
     *
     * @param message 告警内容文本
     * @return 发送是否成功（当前占位实现固定返回 {@code true}）
     */
    @Override
    public boolean send(String message) {
        log.info("==> 【邮件告警】：{}", message);
        // TODO 接入邮件发送服务。
        return true;
    }
}
