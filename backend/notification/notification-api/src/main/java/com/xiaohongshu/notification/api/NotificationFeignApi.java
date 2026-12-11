package com.xiaohongshu.notification.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.notification.dto.CreateNotificationRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** 服务间统一通知写入入口。 */
@FeignClient(name = "notification", path = "/notification/internal")
public interface NotificationFeignApi {
    @PostMapping
    Response<Long> create(@RequestBody CreateNotificationRequest request);
}
