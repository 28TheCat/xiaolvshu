package com.xiaohongshu.user.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.constant.ApiConstants;
import com.xiaohongshu.user.model.dto.req.FindUserByIdReqDTO;
import com.xiaohongshu.user.model.dto.req.FindUsersByIdsReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import java.util.List;

/** 用户服务远程调用契约。 */
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "userFeignApi", url = "${auth.user-url:}")
public interface UserFeignApi {
    String PREFIX = "/user";

    @PostMapping(PREFIX + "/findById")
    Response<FindUserByIdRspDTO> findById(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestBody FindUserByIdReqDTO request);

    /**
     * 批量查询用户信息。
     *
     * @param authorization 当前调用方的登录凭证
     * @param findUsersByIdsReqDTO 用户 ID 集合
     * @return 用户信息列表
     */
    @PostMapping(PREFIX + "/findByIds")
    Response<List<FindUserByIdRspDTO>> findByIds(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestBody FindUsersByIdsReqDTO findUsersByIdsReqDTO);

    /** 读取公开推荐卡片作者摘要，不依赖登录用户上下文。 */
    @PostMapping(PREFIX + "/feed-authors")
    Response<List<FindUserByIdRspDTO>> findPublicFeedAuthors(
            @RequestBody FindUsersByIdsReqDTO request);
}
