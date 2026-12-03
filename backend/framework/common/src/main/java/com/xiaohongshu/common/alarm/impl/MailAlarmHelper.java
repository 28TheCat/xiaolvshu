package com.xiaohongshu.common.alarm.impl;

import com.xiaohongshu.common.alarm.AlarmInterface;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;

/**
 * 基于 Spring {@link MailSender} 的邮件告警实现类。
 * <p>
 * 负责将系统异常或监控告警文本封装为简单纯文本邮件并发送给指定收件人，
 * 发送失败时记录警告日志而不会向上抛出异常，以避免影响主业务流程。
 */
public class MailAlarmHelper implements AlarmInterface {
    /** 日志记录器 */
    private static final Logger log = LoggerFactory.getLogger(MailAlarmHelper.class);
    /** Spring 邮件发送器 */
    private final MailSender mailSender;
    /** 发件人邮箱地址 */
    private final String from;
    /** 收件人邮箱地址 */
    private final String to;
    /** 告警邮件主题 */
    private final String subject;

    /**
     * 构造邮件告警助手实例。
     *
     * @param mailSender Spring 邮件发送器，不能为 {@code null}
     * @param from       发件人邮箱地址，不能为空或空白字符串
     * @param to         收件人邮箱地址，不能为空或空白字符串
     * @param subject    邮件主题，不能为空或空白字符串
     * @throws NullPointerException     当 {@code mailSender} 为 {@code null} 时抛出
     * @throws IllegalArgumentException 当 {@code from}、{@code to} 或 {@code subject} 为空或空白字符串时抛出
     */
    public MailAlarmHelper(MailSender mailSender, String from, String to, String subject) {
        this.mailSender = Objects.requireNonNull(mailSender, "mailSender");
        this.from = requireText(from, "from");
        this.to = requireText(to, "to");
        this.subject = requireText(subject, "subject");
    }

    /**
     * 发送纯文本告警邮件。
     *
     * @param message 告警正文内容
     * @return 发送成功返回 {@code true}；消息为空白或发送失败时返回 {@code false}
     */
    @Override
    public boolean send(String message) {
        // 忽略空内容或纯空白消息，避免发出无意义的告警邮件
        if (message == null || message.isBlank()) {
            return false;
        }
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setTo(to);
        mail.setSubject(subject);
        mail.setText(message);
        try {
            mailSender.send(mail);
            return true;
        } catch (MailException ex) {
            // 告警发送属于旁路通知，捕获异常并记录日志即可，防止阻断主流程
            log.warn("Failed to send alarm email", ex);
            return false;
        }
    }

    /**
     * 校验字符串参数非空且包含非空白字符。
     *
     * @param value 待校验的字符串值
     * @param name  参数名称，用于构造异常提示信息
     * @return 校验通过的原始字符串
     * @throws IllegalArgumentException 当 {@code value} 为 {@code null} 或空白字符串时抛出
     */
    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value;
    }
}
