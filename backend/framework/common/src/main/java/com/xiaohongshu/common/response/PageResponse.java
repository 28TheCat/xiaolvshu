package com.xiaohongshu.common.response;

import com.xiaohongshu.common.Response;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 分页响应结果。
 *
 * @param <T> 分页数据项类型
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PageResponse<T> extends Response<List<T>> {

    private static final long serialVersionUID = 1L;

    /** 当前页码 */
    private long pageNo;
    /** 总数据量 */
    private long totalCount;
    /** 每页展示的数据量 */
    private long pageSize;
    /** 总页数 */
    private long totalPage;

    /**
     * 使用默认每页 10 条构建分页成功响应。
     */
    public static <T> PageResponse<T> success(List<T> data, long pageNo, long totalCount) {
        return success(data, pageNo, totalCount, 10L);
    }

    /**
     * 使用指定每页条数构建分页成功响应。
     */
    public static <T> PageResponse<T> success(
            List<T> data, long pageNo, long totalCount, long pageSize) {
        PageResponse<T> pageResponse = new PageResponse<>();
        pageResponse.setSuccess(true);
        pageResponse.setData(data);
        pageResponse.setPageNo(pageNo);
        pageResponse.setTotalCount(totalCount);
        pageResponse.setPageSize(pageSize);
        pageResponse.setTotalPage(getTotalPage(totalCount, pageSize));
        return pageResponse;
    }

    /**
     * 获取总页数。
     */
    public static long getTotalPage(long totalCount, long pageSize) {
        return pageSize <= 0 || totalCount <= 0 ? 0 : (totalCount - 1) / pageSize + 1;
    }

    /**
     * 获取分页查询的起始偏移量，页码从 1 开始。
     */
    public static long getOffset(long pageNo, long pageSize) {
        return pageNo <= 1 || pageSize <= 0 ? 0 : (pageNo - 1) * pageSize;
    }
}
