package com.xiaohongshu.count.model.dto.rsp;

/** 用户关注及粉丝计数。 */
public record FindUserCountsByIdRspDTO(Long followingTotal, Long fansTotal) {
}
