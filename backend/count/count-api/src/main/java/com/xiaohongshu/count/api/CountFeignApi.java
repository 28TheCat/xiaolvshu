package com.xiaohongshu.count.api;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.count.constant.ApiConstants;
import com.xiaohongshu.count.model.dto.req.FindUserCountsByIdReqDTO;
import com.xiaohongshu.count.model.dto.rsp.FindUserCountsByIdRspDTO;
import com.xiaohongshu.count.model.dto.req.FindNoteCountsByIdsReqDTO;
import com.xiaohongshu.count.model.dto.rsp.FindNoteCountsByIdRspDTO;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 计数服务 Feign 远程调用客户端。
 *
 * <p>供微服务内部其他模块调用，提供用户维度与笔记维度的统计计数查询能力。
 */
@FeignClient(name = ApiConstants.SERVICE_NAME, contextId = "countFeignApi", url = "${count.url:}")
public interface CountFeignApi {

    /** 计数服务接口基础路径前缀。 */
    String PREFIX = "/count";

    /**
     * 查询指定用户的关注、粉丝、获赞、收藏等维度计数。
     *
     * @param findUserCountsByIdReqDTO 用户计数查询请求参数
     * @return 包含用户计数数据的统一响应
     */
    @PostMapping(value = PREFIX + "/user/data")
    Response<FindUserCountsByIdRspDTO> findUserCount(
            @RequestBody FindUserCountsByIdReqDTO findUserCountsByIdReqDTO);

    /**
     * 批量查询多篇笔记的点赞、收藏、评论等维度计数。
     *
     * @param request 笔记计数批量查询请求参数
     * @return 包含笔记计数列表的统一响应
     */
    @PostMapping(value = PREFIX + "/notes/data")
    Response<List<FindNoteCountsByIdRspDTO>> findNotesCount(
            @RequestBody FindNoteCountsByIdsReqDTO request);
}
