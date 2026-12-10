package com.xiaohongshu.count.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.count.constant.ApiConstants;
import com.xiaohongshu.count.model.dto.req.FindUserCountsByIdReqDTO;
import com.xiaohongshu.count.model.dto.rsp.FindUserCountsByIdRspDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** 计数服务的跨服务调用契约。 */
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "countFeignApi", url = "${count.url:}")
public interface CountFeignApi {

    String PREFIX = "/count";

    /** 查询用户计数。 */
    @PostMapping(value = PREFIX + "/user/data")
    Response<FindUserCountsByIdRspDTO> findUserCount(
            @RequestBody FindUserCountsByIdReqDTO findUserCountsByIdReqDTO);
}
