package com.xiaohongshu.auth.config;

import cn.dev33.satoken.stp.StpInterface;
import com.xiaohongshu.auth.service.UserDataClient;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DatabaseStpInterface implements StpInterface {
    private final UserDataClient users;

    public DatabaseStpInterface(UserDataClient users) {
        this.users = users;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return users.findAccess(Long.parseLong(loginId.toString())).permissions();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return users.findAccess(Long.parseLong(loginId.toString())).roles();
    }
}
