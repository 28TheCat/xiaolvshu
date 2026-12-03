package com.xiaohongshu.user.service.impl;

import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.common.SessionVersionGuard;
import com.xiaohongshu.common.UserContext;
import com.xiaohongshu.user.api.UpdateUserPassword;
import com.xiaohongshu.user.dto.req.UpdateUserPasswordReqDTO;
import com.xiaohongshu.user.mapper.UserPasswordMapper;
import com.xiaohongshu.user.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class UserServiceImpl implements UserService {
    private static final Pattern BCRYPT_HASH =
            Pattern.compile("^\\$2[aby]\\$[0-9]{2}\\$[./A-Za-z0-9]{53}$");

    private final UserPasswordMapper passwords;
    private final JdbcTemplate jdbc;

    public UserServiceImpl(UserPasswordMapper passwords, JdbcTemplate jdbc) {
        this.passwords = passwords;
        this.jdbc = jdbc;
    }

    @Override
    public ResponseEntity<Response<Void>> updatePassword(UpdateUserPasswordReqDTO request) {
        long userId = UserContext.requireUserId();
        if (request == null || request.getEncodePassword() == null
                || !BCRYPT_HASH.matcher(request.getEncodePassword()).matches()) {
            return ResponseEntity.badRequest().body(Response.fail(
                    CommonErrorCode.BAD_REQUEST.getErrorCode(), "密码格式无效"));
        }

        var versions = jdbc.query("""
                        SELECT session_version FROM t_user
                        WHERE id = ? AND status = 0 AND is_deleted = 0
                        """,
                (row, index) -> row.getLong(1), userId);
        if (versions.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Response.fail(
                    CommonErrorCode.UNAUTHORIZED.getErrorCode(), "身份验证失败"));
        }

        long sessionVersion = versions.get(0);
        if (!SessionVersionGuard.matchesToken(sessionVersion)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Response.fail(
                    CommonErrorCode.UNAUTHORIZED.getErrorCode(), "登录状态已失效"));
        }

        var update = new UpdateUserPassword(userId, sessionVersion, request.getEncodePassword());
        if (passwords.updatePassword(update) != 1) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Response.fail(
                    "USER-20001", "密码状态已变更，请重新登录后重试"));
        }
        return ResponseEntity.ok(Response.success());
    }
}
