package com.xiaohongshu.user.service.impl;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.user.mapper.PermissionMapper;
import com.xiaohongshu.user.model.dataobject.PermissionDO;
import com.xiaohongshu.user.model.dataobject.RoleDO;
import com.xiaohongshu.user.model.dataobject.RolePermissionDO;
import com.xiaohongshu.user.service.RolePermissionSyncService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 角色-权限集合同步服务实现。
 * <p>
 * 从数据库加载启用且未逻辑删除的角色、权限及关联关系，按 {@code role:permissions:{roleKey}}
 * 写入 Redis，并清理已禁用或已删除角色的残留缓存键。
 * </p>
 */
@Slf4j
@Service
public class RolePermissionSyncServiceImpl implements RolePermissionSyncService {

    private static final int SCAN_BATCH_SIZE = 500;

    private final PermissionMapper permissionMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    public RolePermissionSyncServiceImpl(PermissionMapper permissionMapper,
                                         RedisTemplate<String, Object> redisTemplate) {
        this.permissionMapper = permissionMapper;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public int syncAll() {
        Map<Long, String> roleIdToKey = loadEnabledRoles();
        Map<Long, String> permissionIdToKey = loadEnabledPermissions();
        Map<Long, Set<String>> rolePermissionsMap = groupPermissionsByRole(roleIdToKey, permissionIdToKey);

        Set<String> activeKeys = new HashSet<>();
        for (Map.Entry<Long, String> entry : roleIdToKey.entrySet()) {
            String redisKey = RedisKeyConstants.buildRolePermissionsKey(entry.getValue());
            Set<String> permissionKeys = rolePermissionsMap.getOrDefault(entry.getKey(), Set.of());
            redisTemplate.opsForValue().set(redisKey, List.copyOf(permissionKeys));
            activeKeys.add(redisKey);
        }

        int deletedCount = cleanupStaleKeys(activeKeys);
        log.info("==> 角色-权限集合同步完成，共写入 {} 个有效角色，清理 {} 个失效缓存键",
                activeKeys.size(), deletedCount);
        return activeKeys.size();
    }

    private Map<Long, String> loadEnabledRoles() {
        List<RoleDO> roles = permissionMapper.findEnabledRoles();
        Map<Long, String> roleIdToKey = new HashMap<>();
        if (roles == null) {
            return roleIdToKey;
        }
        for (RoleDO role : roles) {
            if (role != null && role.getId() != null && StringUtils.hasText(role.getRoleKey())) {
                roleIdToKey.put(role.getId(), role.getRoleKey());
            }
        }
        return roleIdToKey;
    }

    private Map<Long, String> loadEnabledPermissions() {
        List<PermissionDO> permissions = permissionMapper.findEnabledPermissions();
        Map<Long, String> permissionIdToKey = new HashMap<>();
        if (permissions == null) {
            return permissionIdToKey;
        }
        for (PermissionDO permission : permissions) {
            if (permission != null && permission.getId() != null
                    && StringUtils.hasText(permission.getPermissionKey())) {
                permissionIdToKey.put(permission.getId(), permission.getPermissionKey());
            }
        }
        return permissionIdToKey;
    }

    private Map<Long, Set<String>> groupPermissionsByRole(Map<Long, String> roleIdToKey,
                                                          Map<Long, String> permissionIdToKey) {
        Map<Long, Set<String>> grouped = new HashMap<>();
        List<RolePermissionDO> relations = permissionMapper.findAllRolePermissions();
        if (relations == null) {
            return grouped;
        }
        for (RolePermissionDO relation : relations) {
            if (relation == null || relation.getRoleId() == null || relation.getPermissionId() == null) {
                continue;
            }
            if (!roleIdToKey.containsKey(relation.getRoleId())) {
                continue;
            }
            String permissionKey = permissionIdToKey.get(relation.getPermissionId());
            if (permissionKey != null) {
                grouped.computeIfAbsent(relation.getRoleId(), ignored -> new LinkedHashSet<>())
                        .add(permissionKey);
            }
        }
        return grouped;
    }

    private int cleanupStaleKeys(Set<String> activeKeys) {
        ScanOptions options = ScanOptions.scanOptions()
                .match(RedisKeyConstants.ROLE_PERMISSIONS_KEY_PREFIX + "*")
                .count(SCAN_BATCH_SIZE)
                .build();
        List<String> staleKeys = new ArrayList<>();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            if (cursor != null) {
                while (cursor.hasNext()) {
                    String key = cursor.next();
                    if (!activeKeys.contains(key)) {
                        staleKeys.add(key);
                    }
                }
            }
        }
        if (!staleKeys.isEmpty()) {
            redisTemplate.delete(staleKeys);
        }
        return staleKeys.size();
    }
}
