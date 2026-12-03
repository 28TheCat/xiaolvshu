package com.xiaohongshu.auth;

import com.xiaohongshu.auth.mapper.generated.*;
import com.xiaohongshu.auth.model.dataobject.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:rbac_mapper_test;MODE=MySQL;DB_CLOSE_DELAY=-1")
class RbacDOMapperIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired RoleDOMapper roles;
    @Autowired PermissionDOMapper permissions;
    @Autowired UserRoleDOMapper userRoles;
    @Autowired RolePermissionDOMapper rolePermissions;

    @BeforeEach void setUp() {
        jdbc.execute("DROP TABLE IF EXISTS t_user_role_rel");
        jdbc.execute("DROP TABLE IF EXISTS t_role_permission_rel");
        jdbc.execute("DROP TABLE IF EXISTS t_role");
        jdbc.execute("DROP TABLE IF EXISTS t_permission");
        jdbc.execute("CREATE TABLE t_role (id BIGINT AUTO_INCREMENT PRIMARY KEY, role_name VARCHAR(32) NOT NULL, role_key VARCHAR(32) NOT NULL UNIQUE, status TINYINT NOT NULL DEFAULT 0, sort INT UNSIGNED NOT NULL DEFAULT 0, remark VARCHAR(255), create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, is_deleted BIT NOT NULL DEFAULT 0)");
        jdbc.execute("CREATE TABLE t_permission (id BIGINT AUTO_INCREMENT PRIMARY KEY, parent_id BIGINT NOT NULL DEFAULT 0, name VARCHAR(16) NOT NULL, type TINYINT UNSIGNED NOT NULL, menu_url VARCHAR(32) NOT NULL DEFAULT '', menu_icon VARCHAR(255) NOT NULL DEFAULT '', sort INT UNSIGNED NOT NULL DEFAULT 0, permission_key VARCHAR(64) NOT NULL, status TINYINT UNSIGNED NOT NULL DEFAULT 0, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, is_deleted BIT NOT NULL DEFAULT 0)");
        jdbc.execute("CREATE TABLE t_user_role_rel (id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, role_id BIGINT NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, is_deleted BIT NOT NULL DEFAULT 0)");
        jdbc.execute("CREATE TABLE t_role_permission_rel (id BIGINT AUTO_INCREMENT PRIMARY KEY, role_id BIGINT NOT NULL, permission_id BIGINT NOT NULL, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, is_deleted BIT NOT NULL DEFAULT 0)");
    }

    @Test void mapsRbacRecordsAndCompositeKeys() {
        RoleDO role = new RoleDO();
        role.setRoleKey("user"); role.setRoleName("普通用户"); role.setStatus(0); role.setSort(0);
        assertThat(roles.insertSelective(role)).isEqualTo(1);
        assertThat(role.getId()).isNotNull();
        role.setRoleName("用户");
        assertThat(roles.updateByPrimaryKeySelective(role)).isEqualTo(1);
        assertThat(roles.selectByPrimaryKey(role.getId()).getRoleName()).isEqualTo("用户");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_role", Integer.class)).isEqualTo(1);

        PermissionDO permission = new PermissionDO();
        permission.setParentId(0L); permission.setName("发布笔记"); permission.setType(3);
        permission.setMenuUrl(""); permission.setMenuIcon(""); permission.setSort(0);
        permission.setPermissionKey("note:publish"); permission.setStatus(0); permission.setIsDeleted(false);
        assertThat(permissions.insertSelective(permission)).isEqualTo(1);
        assertThat(permission.getId()).isNotNull();
        permission.setName("笔记发布");
        assertThat(permissions.updateByPrimaryKeySelective(permission)).isEqualTo(1);
        assertThat(permissions.selectByPrimaryKey(permission.getId()).getName()).isEqualTo("笔记发布");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_permission", Integer.class)).isEqualTo(1);

        UserRoleDO userRole = new UserRoleDO();
        userRole.setUserId(7L); userRole.setRoleId(role.getId());
        assertThat(userRoles.insert(userRole)).isEqualTo(1);
        assertThat(userRoles.selectByPrimaryKey(7L, role.getId()).getUserId()).isEqualTo(7L);
        assertThat(userRoles.selectAll()).hasSize(1);
        assertThat(userRoles.deleteByPrimaryKey(8L, role.getId())).isZero();
        assertThat(userRoles.deleteByPrimaryKey(7L, role.getId())).isEqualTo(1);

        RolePermissionDO rolePermission = new RolePermissionDO();
        rolePermission.setRoleId(role.getId()); rolePermission.setPermissionId(permission.getId());
        assertThat(rolePermissions.insert(rolePermission)).isEqualTo(1);
        assertThat(rolePermissions.selectByPrimaryKey(role.getId(), permission.getId()).getPermissionId()).isEqualTo(permission.getId());
        assertThat(rolePermissions.selectAll()).hasSize(1);
        assertThat(rolePermissions.deleteByPrimaryKey(role.getId(), permission.getId())).isEqualTo(1);
        assertThat(permissions.deleteByPrimaryKey(permission.getId())).isEqualTo(1);
        assertThat(roles.deleteByPrimaryKey(role.getId())).isEqualTo(1);
    }
}
