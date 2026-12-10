package com.xiaohongshu.userrelation.model.vo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FindFollowingListReqVO {

    @NotNull(message = "查询用户 ID 不能为空")
    @Positive(message = "查询用户 ID 必须大于 0")
    private Long userId;

    @NotNull(message = "页码不能为空")
    @Positive(message = "页码必须大于 0")
    private Integer pageNo = 1; // 默认值为第一页
}
