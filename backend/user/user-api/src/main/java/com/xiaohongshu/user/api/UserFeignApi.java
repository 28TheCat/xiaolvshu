package com.xiaohongshu.user.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.constant.ApiConstants;
import com.xiaohongshu.user.model.dto.req.FindUserByIdReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/** 用户服务远程调用契约。 */
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "userFeignApi", url = "${auth.user-url:}")
public interface UserFeignApi {
    @PostMapping("/user/findById")
    Response<FindUserByIdRspDTO> findById(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestBody FindUserByIdReqDTO request);
}
