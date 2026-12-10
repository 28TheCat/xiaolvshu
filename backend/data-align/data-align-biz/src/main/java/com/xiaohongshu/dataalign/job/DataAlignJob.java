package com.xiaohongshu.dataalign.job;

import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import com.xiaohongshu.dataalign.domain.mapper.CreateTableMapper;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Example XXL-Job handler for data alignment tasks. */
@Component
public class DataAlignJob {

    private static final Logger log = LoggerFactory.getLogger(DataAlignJob.class);

    @Resource
    private CreateTableMapper createTableMapper;

    /**
     * Handler name to configure in the XXL-Job admin console. Rebuilds the
     * persisted user relation counts from the canonical t_following table.
     */
    @XxlJob(value = "dataAlignJob", init = "init", destroy = "destroy")
    public void execute() {
        int shardIndex = XxlJobHelper.getShardIndex();
        int shardTotal = XxlJobHelper.getShardTotal();
        if (shardTotal <= 0 || shardIndex < 0 || shardIndex >= shardTotal) {
            String message = "XXL-JOB 分片参数无效: shardIndex=" + shardIndex + ", shardTotal=" + shardTotal;
            XxlJobHelper.log(message);
            XxlJobHelper.handleFail(message);
            return;
        }
        XxlJobHelper.log("开始对齐用户关注数和粉丝数，数据源=t_following，分片={}/{}", shardIndex, shardTotal);
        try {
            int affectedRows = createTableMapper.reconcileUserRelationCounts(shardIndex, shardTotal);
            XxlJobHelper.log("用户关系计数对齐完成，分片={}/{}，数据库影响行数={}", shardIndex, shardTotal, affectedRows);
        } catch (Exception exception) {
            String message = "用户关系计数对齐失败: " + exception.getMessage();
            XxlJobHelper.log(message);
            log.error(message, exception);
            XxlJobHelper.handleFail(message);
        }
    }

    /** Called by XXL-Job when the handler is initialized. */
    public void init() {
        log.info("XXL-Job handler dataAlignJob initialized");
    }

    /** Called by XXL-Job when the handler is destroyed. */
    public void destroy() {
        log.info("XXL-Job handler dataAlignJob destroyed");
    }
}
