package com.xiaohongshu.notification.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.notification.dto.CreateNotificationRequest;
import com.xiaohongshu.notification.service.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@Validated
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) { this.notifications = notifications; }

    @PostMapping("/notification/internal")
    public Response<Long> create(@Valid @RequestBody CreateNotificationRequest request) {
        return Response.success(notifications.create(request));
    }

    @GetMapping("/notifications/{type:comments|likes|collections|follows}")
    public Response<Map<String, Object>> list(@PathVariable String type,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit) {
        return Response.success(notifications.list(StpUtil.getLoginIdAsLong(), type, page, limit));
    }

    @GetMapping("/notifications/unread-count")
    public Response<Map<String, Long>> unreadCount() {
        return Response.success(Map.of("count", notifications.unreadCount(StpUtil.getLoginIdAsLong())));
    }

    @GetMapping("/notifications/unread-count-by-type")
    public Response<Map<String, Long>> unreadCountByType() {
        return Response.success(notifications.unreadCountByType(StpUtil.getLoginIdAsLong()));
    }

    @PutMapping("/notifications/{id}/read")
    public Response<Void> markRead(@PathVariable long id) {
        notifications.markRead(StpUtil.getLoginIdAsLong(), id);
        return Response.success();
    }

    @PutMapping("/notifications/read-all")
    public Response<Void> markAllRead() {
        notifications.markAllRead(StpUtil.getLoginIdAsLong());
        return Response.success();
    }

    @DeleteMapping("/notifications/{id}")
    public Response<Void> delete(@PathVariable long id) {
        notifications.delete(StpUtil.getLoginIdAsLong(), id);
        return Response.success();
    }
}
