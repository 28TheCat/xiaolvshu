package com.xiaohongshu.comment.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.comment.model.dto.CommentDTO;
import com.xiaohongshu.kv.api.KeyValueFeignApi;
import com.xiaohongshu.kv.dto.req.AddCommentContentReqDTO;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.remoting.protocol.heartbeat.MessageModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** RocketMQ 批量消费者配置。 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(prefix = "rocketmq", name = "enabled", havingValue = "true")
public class RocketMQConsumerConfig {

    private static final Logger log = LoggerFactory.getLogger(RocketMQConsumerConfig.class);

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnProperty(prefix = "rocketmq.consumer", name = "enabled", havingValue = "true")
    DefaultMQPushConsumer commentBatchConsumer(
            ObjectMapper objectMapper,
            KeyValueFeignApi keyValueFeignApi,
            @Value("${rocketmq.name-server}") String nameServer,
            @Value("${rocketmq.consumer.group}") String group,
            @Value("${rocketmq.consumer.topic}") String topic,
            @Value("${rocketmq.consumer.tag:*}") String tag,
            @Value("${rocketmq.consumer.batch-size:32}") int batchSize,
            @Value("${rocketmq.consumer.message-model:BROADCASTING}") String messageModel,
            @Value("${rocketmq.consumer.max-reconsume-times:0}") int maxReconsumeTimes)
            throws MQClientException {
        var consumer = new DefaultMQPushConsumer(group);
        consumer.setNamesrvAddr(nameServer);
        consumer.setMaxReconsumeTimes(maxReconsumeTimes);
        consumer.setConsumeMessageBatchMaxSize(batchSize);
        consumer.setMessageModel(MessageModel.valueOf(messageModel.trim().toUpperCase()));
        consumer.subscribe(topic, tag);
        consumer.registerMessageListener((MessageListenerConcurrently) (messages, context) -> {
            try {
                List<AddCommentContentReqDTO> contents = messages.stream()
                        .map(message -> deserialize(objectMapper, message))
                        .filter(Objects::nonNull)
                        .filter(dto -> dto.getContent() != null && !dto.getContent().isBlank())
                        .map(dto -> new AddCommentContentReqDTO(
                                dto.getNoteId(), dto.getYearMonth(), dto.getContentId(), dto.getContent()))
                        .collect(Collectors.toList());
                if (!contents.isEmpty()) {
                    var response = keyValueFeignApi.batchAddCommentContent(contents);
                    if (response == null || !response.isSuccess()) {
                        log.warn("批量写入评论正文失败, messageCount: {}", messages.size());
                        return ConsumeConcurrentlyStatus.RECONSUME_LATER;
                    }
                }
                log.info("评论正文批量写入完成, messageCount: {}, contentCount: {}",
                        messages.size(), contents.size());
                return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
            } catch (Exception exception) {
                log.error("批量写入评论正文异常, messageCount: {}", messages.size(), exception);
                return ConsumeConcurrentlyStatus.RECONSUME_LATER;
            }
        });
        consumer.start();
        return consumer;
    }

    private static CommentDTO deserialize(ObjectMapper objectMapper, MessageExt message) {
        try {
            return objectMapper.readValue(message.getBody(), CommentDTO.class);
        } catch (Exception exception) {
            throw new IllegalArgumentException("评论消息格式无效, msgId=" + message.getMsgId(), exception);
        }
    }
}
