package com.xiaohongshu.note.security;

import com.xiaohongshu.common.BizException;
import com.xiaohongshu.common.CommonErrorCode;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.UserAccess;
import com.xiaohongshu.user.api.client.UserLoginClient;
import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Checks note moderation access against the authoritative user RBAC store. */
@Component
public class NoteAuditAccess {
    private static final String AUDIT_PERMISSION = "note:audit";
    private static final String ADMIN_ROLE = "admin";

    private final UserLoginClient users;
    private final String lookupToken;

    public NoteAuditAccess(UserLoginClient users,
            @Value("${auth.user-login-lookup-token:${USER_LOGIN_LOOKUP_TOKEN:}}") String lookupToken) {
        this.users = users;
        this.lookupToken = lookupToken;
    }

    /** Rejects non-admin callers and fails closed if the RBAC lookup is unavailable. */
    public void requireAuditAccess(Long userId) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (lookupToken == null || lookupToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "审核权限服务未配置");
        }

        final UserAccess access;
        try {
            Response<UserAccess> response = users.findAccess(lookupToken, new UserLoginClient.IdLookup(userId));
            if (response == null || !response.isSuccess() || response.getData() == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "无法查询审核权限");
            }
            access = response.getData();
        } catch (FeignException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "无法查询审核权限", exception);
        }

        boolean allowed = (access.roles() != null && access.roles().contains(ADMIN_ROLE))
                || (access.permissions() != null && access.permissions().contains(AUDIT_PERMISSION));
        if (!allowed) {
            throw new BizException(CommonErrorCode.FORBIDDEN);
        }
    }
}
