package com.xiaohongshu.auth.service;

import com.xiaohongshu.auth.model.vo.user.UserLoginReqVO;
import com.xiaohongshu.common.Response;
import org.springframework.http.ResponseEntity;

public interface UserService {
    ResponseEntity<Response<String>> passwordLogin(String phone, String password);

    ResponseEntity<Response<String>> loginAndRegister(UserLoginReqVO request);
}
