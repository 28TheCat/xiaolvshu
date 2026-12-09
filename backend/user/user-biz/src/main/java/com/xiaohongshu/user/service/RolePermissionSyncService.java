package com.xiaohongshu.user.service;

/**
 * 角色-权限集合同步服务接口，负责将数据库中的有效 RBAC 角色权限映射同步至 Redis。
 */
public interface RolePermissionSyncService {

    /**
     * 全量同步启用且未逻辑删除的角色及其权限集合到 Redis，并清理已失效角色的旧缓存。
     *
     * @return 本次同步的有效角色数量
     */
    int syncAll();
}
