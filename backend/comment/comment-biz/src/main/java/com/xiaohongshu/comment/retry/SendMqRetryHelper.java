package com.xiaohongshu.comment.retry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.common.message.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.task.TaskExecutor;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;

/** 使用独立线程和 RetryTemplate 发送 RocketMQ 消息。 */
@Component
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true")
public class SendMqRetryHelper {

    private static final Logger log = LoggerFactory.getLogger(SendMqRetryHelper.class);

    private final DefaultMQProducer producer;
    private final ObjectMapper objectMapper;
    private final RetryTemplate retryTemplate;
    private final TaskExecutor mqExecutor;

    public SendMqRetryHelper(DefaultMQProducer producer, ObjectMapper objectMapper,
                             RetryTemplate retryTemplate,
                             @Qualifier("mqExecutor") TaskExecutor mqExecutor) {
        this.producer = producer;
        this.objectMapper = objectMapper;
        this.retryTemplate = retryTemplate;
        this.mqExecutor = mqExecutor;
    }

    /** 异步发送评论消息；异步回调失败后交由独立线程通过 RetryTemplate 重试。 */
    public void send(String topic, String tag, CommentDTO publishCommentMqDTO) {
        log.info("==> 开始异步发送 MQ, Topic: {}, Tag: {}, publishCommentMqDTO: {}",
                topic, tag, publishCommentMqDTO);
        mqExecutor.execute(() -> {
            try {
                byte[] body = objectMapper.writeValueAsBytes(publishCommentMqDTO);
                Message message = new Message(topic, tag, body);
                producer.send(message, new SendCallback() {
                    @Override
                    public void onSuccess(org.apache.rocketmq.client.producer.SendResult sendResult) {
                        log.info("MQ 异步发送成功, Topic: {}, Tag: {}, msgId: {}",
                                topic, tag, sendResult.getMsgId());
                    }

                    @Override
                    public void onException(Throwable cause) {
                        log.warn("MQ 异步发送失败，转入自定义重试, Topic: {}, Tag: {}", topic, tag, cause);
                        mqExecutor.execute(() -> retrySend(topic, tag, message, publishCommentMqDTO, cause));
                    }
                });
            } catch (Exception e) {
                log.error("MQ 异步发送初始化失败, Topic: {}, Tag: {}", topic, tag, e);
                retrySend(topic, tag, null, publishCommentMqDTO, e);
            }
        });
    }

    private void retrySend(String topic, String tag, Message originalMessage, CommentDTO publishCommentMqDTO,
                           Throwable firstFailure) {
        try {
            retryTemplate.execute(context -> {
                Message message = originalMessage;
                if (message == null) {
                    message = new Message(topic, tag, objectMapper.writeValueAsBytes(publishCommentMqDTO));
                }
                producer.send(message);
                return null;
            });
            log.info("MQ 重试发送成功, Topic: {}, Tag: {}", topic, tag);
        } catch (Exception retryFailure) {
            retryFailure.addSuppressed(firstFailure);
            fallback(topic, tag, publishCommentMqDTO, retryFailure);
        }
    }

    /** 多次发送失败后的兜底处理入口。 */
    private void fallback(String topic, String tag, CommentDTO publishCommentMqDTO, Exception cause) {
        log.error("MQ 多次发送失败，执行兜底处理, Topic: {}, Tag: {}, publishCommentMqDTO: {}",
                topic, tag, publishCommentMqDTO, cause);
    }
}
