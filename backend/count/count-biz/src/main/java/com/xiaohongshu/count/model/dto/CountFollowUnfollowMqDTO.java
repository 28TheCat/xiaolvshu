package com.xiaohongshu.count.model.dto;

import lombok.Data;

/** MQ 消息体：关注或取关关系变更。 */
@Data
public class CountFollowUnfollowMqDTO {

    /** 原用户 */
    private Long userId;

    /** 目标用户 */
    private Long targetUserId;

    /** 1：关注，0：取关 */
    private Integer type;

    /** 关系事件时间戳（毫秒），用于去重并屏蔽乱序消息。 */
    private Long eventTime;
}
