package com.xiaohongshu.user.service;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.dto.req.UpdateUserPasswordReqDTO;
import org.springframework.http.ResponseEntity;

public interface UserService {
    /** 校验旧密码后更新当前登录用户的密码。 */
    ResponseEntity<Response<Void>> updatePassword(UpdateUserPasswordReqDTO updateUserPasswordReqDTO);
}
