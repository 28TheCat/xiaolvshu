package com.xiaohongshu.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 通用站内通知写入请求。payload 用于保留不同通知类型需要的扩展字段。 */
public record CreateNotificationRequest(
        @NotNull @Positive Long recipientId,
        Long senderId,
        @NotNull @Positive Integer type,
        @NotBlank String title,
        @NotBlank String eventKey,
        String payload) { }
