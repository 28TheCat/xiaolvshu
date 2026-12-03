package com.xiaohongshu.auth.runner;

import com.xiaohongshu.auth.service.RolePermissionSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 认证服务启动时将【角色-权限集合】全量同步至 Redis。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.role-permission-sync.enabled", havingValue = "true", matchIfMissing = true)
public class PushRolePermissionsRunner implements ApplicationRunner {

    private final RolePermissionSyncService rolePermissionSyncService;

    public PushRolePermissionsRunner(RolePermissionSyncService rolePermissionSyncService) {
        this.rolePermissionSyncService = rolePermissionSyncService;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("==> 开始同步【角色-权限集合】数据到 Redis...");
        try {
            rolePermissionSyncService.syncAll();
        } catch (Exception ex) {
            log.error("==> 同步【角色-权限集合】数据到 Redis 失败", ex);
        }
    }
}
