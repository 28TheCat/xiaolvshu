package com.xiaohongshu.user.model.dto.rsp;

/** 个人主页资料及统计。 */
public record FindUserProfileRspDTO(
        Long userId,
        String avatar,
        String nickname,
        String xiaohashuId,
        Integer sex,
        Integer age,
        String introduction,
        String followingTotal,
        String fansTotal,
        String likeAndCollectTotal,
        String noteTotal,
        String likeTotal,
        String collectTotal) {
}
