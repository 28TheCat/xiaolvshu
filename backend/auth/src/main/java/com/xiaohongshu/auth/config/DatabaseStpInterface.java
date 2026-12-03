package com.xiaohongshu.auth.config;

import cn.dev33.satoken.stp.StpInterface;
import com.xiaohongshu.auth.mapper.PermissionMapper;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Sa-Token 权限与角色数据源实现，基于数据库 Mapper 动态查询当前登录用户的权限和角色集合。
 */
@Component
public class DatabaseStpInterface implements StpInterface {
    /** 权限与角色数据访问对象 */
    private final PermissionMapper permissions;

    /**
     * 构造方法，注入权限数据访问 Mapper。
     *
     * @param permissions 权限与角色查询 Mapper
     */
    public DatabaseStpInterface(PermissionMapper permissions) { this.permissions = permissions; }

    /**
     * 查询指定登录账号拥有的权限标识列表（由 Sa-Token 鉴权框架在权限校验时回调）。
     *
     * @param loginId 当前登录账号 ID
     * @param loginType 登录账号体系类型
     * @return 该账号拥有的权限标识列表
     */
    @Override public List<String> getPermissionList(Object loginId, String loginType) {
        // 将 Sa-Token 传入的 loginId 转为字符串后查询数据库权限表
        return permissions.findPermissions(loginId.toString());
    }

    /**
     * 查询指定登录账号拥有的角色标识列表（由 Sa-Token 鉴权框架在角色校验时回调）。
     *
     * @param loginId 当前登录账号 ID
     * @param loginType 登录账号体系类型
     * @return 该账号拥有的角色标识列表
     */
    @Override public List<String> getRoleList(Object loginId, String loginType) {
        // 将 Sa-Token 传入的 loginId 转为字符串后查询数据库角色表
        return permissions.findRoles(loginId.toString());
    }
}
