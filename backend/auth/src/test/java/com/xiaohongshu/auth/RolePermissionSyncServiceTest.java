package com.xiaohongshu.auth;

import com.xiaohongshu.common.constant.RedisKeyConstants;
import com.xiaohongshu.auth.mapper.PermissionMapper;
import com.xiaohongshu.auth.model.dataobject.PermissionDO;
import com.xiaohongshu.auth.model.dataobject.RoleDO;
import com.xiaohongshu.auth.model.dataobject.RolePermissionDO;
import com.xiaohongshu.auth.runner.PushRolePermissionsRunner;
import com.xiaohongshu.auth.service.impl.RolePermissionSyncServiceImpl;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.ValueOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RolePermissionSyncServiceTest {

    @Mock
    private PermissionMapper permissionMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    private RolePermissionSyncServiceImpl syncService;

    @BeforeEach
    void setUp() {
        syncService = new RolePermissionSyncServiceImpl(permissionMapper, redisTemplate);
    }

    @Test
    void syncAllWritesActiveRolesAndCleansStaleKeys() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        RoleDO userRole = role(1L, "user");
        RoleDO adminRole = role(2L, "admin");
        RoleDO emptyRole = role(3L, "guest");
        when(permissionMapper.findEnabledRoles()).thenReturn(List.of(userRole, adminRole, emptyRole));

        PermissionDO notePublish = permission(10L, "note:publish");
        PermissionDO commentPublish = permission(11L, "comment:publish");
        PermissionDO adminDiag = permission(12L, "admin:diagnostics");
        when(permissionMapper.findEnabledPermissions()).thenReturn(List.of(notePublish, commentPublish, adminDiag));

        // 包含重复关联、已禁用/不存在权限(99L)、已禁用/不存在角色(999L)
        when(permissionMapper.findAllRolePermissions()).thenReturn(List.of(
                relation(1L, 10L),
                relation(1L, 11L),
                relation(1L, 10L),
                relation(1L, 99L),
                relation(2L, 10L),
                relation(2L, 11L),
                relation(2L, 12L),
                relation(999L, 10L)
        ));

        @SuppressWarnings("unchecked")
        Cursor<String> cursor = mock(Cursor.class);
        when(cursor.hasNext()).thenReturn(true, true, false);
        when(cursor.next()).thenReturn(
                RedisKeyConstants.buildRolePermissionsKey("user"),
                RedisKeyConstants.buildRolePermissionsKey("deprecated_role")
        );
        when(redisTemplate.scan(any(ScanOptions.class))).thenReturn(cursor);

        int syncedCount = syncService.syncAll();

        assertThat(syncedCount).isEqualTo(3);
        verify(valueOperations).set(
                RedisKeyConstants.buildRolePermissionsKey("user"),
                List.of("note:publish", "comment:publish")
        );
        verify(valueOperations).set(
                RedisKeyConstants.buildRolePermissionsKey("admin"),
                List.of("note:publish", "comment:publish", "admin:diagnostics")
        );
        verify(valueOperations).set(
                RedisKeyConstants.buildRolePermissionsKey("guest"),
                List.of()
        );
        verify(redisTemplate).delete(List.of(RedisKeyConstants.buildRolePermissionsKey("deprecated_role")));
    }

    @Test
    void runnerHandlesSyncExceptionGracefully() {
        when(permissionMapper.findEnabledRoles()).thenThrow(new IllegalStateException("db unavailable"));
        PushRolePermissionsRunner runner = new PushRolePermissionsRunner(syncService);

        runner.run(new DefaultApplicationArguments());
        verify(permissionMapper).findEnabledRoles();
    }

    private static RoleDO role(Long id, String roleKey) {
        RoleDO role = new RoleDO();
        role.setId(id);
        role.setRoleKey(roleKey);
        return role;
    }

    private static PermissionDO permission(Long id, String permissionKey) {
        PermissionDO permission = new PermissionDO();
        permission.setId(id);
        permission.setPermissionKey(permissionKey);
        return permission;
    }

    private static RolePermissionDO relation(Long roleId, Long permissionId) {
        RolePermissionDO relation = new RolePermissionDO();
        relation.setRoleId(roleId);
        relation.setPermissionId(permissionId);
        return relation;
    }
}
