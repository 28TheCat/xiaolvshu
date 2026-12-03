package com.xiaohongshu.auth.alarm.impl;

import com.xiaohongshu.auth.alarm.AlarmInterface;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 短信告警助手实现类，用于在系统异常时通过短信渠道发送告警通知。
 */
public class SmsAlarmHelper implements AlarmInterface {
    /** 短信告警日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(SmsAlarmHelper.class);

    @Override
    public String getAlarmType() {
        return "sms";
    }

    /**
     * 发送短信告警消息。
     *
     * @param message 告警内容文本
     * @return 发送是否成功（当前占位实现固定返回 {@code true}）
     */
    @Override
    public boolean send(String message) {
        log.info("==> 【短信告警】：{}", message);
        // TODO 接入短信发送服务。
        return true;
    }
}
