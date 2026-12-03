package com.xiaohongshu.common.alarm;

import com.xiaohongshu.common.alarm.impl.MailAlarmHelper;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link MailAlarmHelper} 邮件告警工具类单元测试。
 */
class MailAlarmHelperTest {
    /**
     * 验证邮件告警发送的核心行为：
     * 1. 有效告警内容应按配置组装发件人、收件人、主题与正文并成功发送；
     * 2. 空白告警内容应被过滤，不触发发送并返回 {@code false}；
     * 3. 底层 {@link MailSender} 抛出发送异常时应兜底捕获并返回 {@code false}。
     */
    @Test
    void sendsConfiguredMessageAndReportsFailures() {
        // 构造本地桩 MailSender，记录最后发送的邮件并支持模拟发送失败
        class Sender implements MailSender {
            SimpleMailMessage sent;
            boolean fail;
            @Override public void send(SimpleMailMessage message) {
                if (fail) throw new MailSendException("unavailable");
                sent = message;
            }
            @Override public void send(SimpleMailMessage... messages) {
                for (SimpleMailMessage message : messages) send(message);
            }
        }
        Sender sender = new Sender();
        AlarmInterface alarm = new MailAlarmHelper(sender, "from@example.com", "to@example.com", "告警");
        // 验证正常告警发送成功且邮件头与正文内容一致
        assertTrue(alarm.send("服务不可用"));
        assertEquals("from@example.com", sender.sent.getFrom());
        assertArrayEquals(new String[]{"to@example.com"}, sender.sent.getTo());
        assertEquals("告警", sender.sent.getSubject());
        assertEquals("服务不可用", sender.sent.getText());
        // 验证纯空白文本不会触发邮件发送
        assertFalse(alarm.send(" "));
        // 模拟邮件服务器故障，验证发送失败时返回 false 而不向上抛出异常
        sender.fail = true;
        assertFalse(alarm.send("服务不可用"));
    }
}
