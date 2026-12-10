package com.xiaohongshu.dataalign.job;

import com.xiaohongshu.dataalign.constant.TableConstants;
import com.xiaohongshu.dataalign.domain.mapper.CreateTableMapper;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import jakarta.annotation.Resource;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 日增量数据对齐临时表自动创建任务。
 *
 * <p>配合 XXL-JOB 分片机制，提前为次日生成各维度（关注、粉丝、点赞、收藏、发布）的分片临时表。
 */
@Component
public class CreateTableXxlJob {

    private static final DateTimeFormatter TABLE_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 临时表分片总数。 */
    @Value("${table.shards}")
    private int tableShards;

    @Resource
    private CreateTableMapper createTableMapper;

    /**
     * 为当前执行器分片创建次日所需的全部日增量临时表。
     *
     * <p>按 {@code shardIndex + n * shardTotal} 步长分配分片键，确保集群内各执行器无冲突地完成建表。
     */
    @XxlJob("createTableJobHandler")
    public void createTableJobHandler() {
        int shardIndex = XxlJobHelper.getShardIndex();
        int shardTotal = XxlJobHelper.getShardTotal();
        if (shardTotal <= 0 || shardIndex < 0 || shardIndex >= shardTotal) {
            String message = "XXL-JOB 分片参数无效: shardIndex=" + shardIndex + ", shardTotal=" + shardTotal;
            XxlJobHelper.log(message);
            XxlJobHelper.handleFail(message);
            return;
        }
        String date = LocalDate.now(TableConstants.BUSINESS_ZONE).plusDays(1).format(TABLE_DATE_FORMATTER);
        XxlJobHelper.log("## 开始创建日增量数据表，日期: {}，分片={}/{}...", date, shardIndex, shardTotal);

        for (int hashKey = shardIndex; hashKey < tableShards; hashKey += shardTotal) {
            String tableNameSuffix = TableConstants.buildTableNameSuffix(date, hashKey);
            createTableMapper.createDataAlignFollowingCountTempTable(tableNameSuffix);
            createTableMapper.createDataAlignFansCountTempTable(tableNameSuffix);
            createTableMapper.createDataAlignNoteCollectCountTempTable(tableNameSuffix);
            createTableMapper.createDataAlignUserCollectCountTempTable(tableNameSuffix);
            createTableMapper.createDataAlignUserLikeCountTempTable(tableNameSuffix);
            createTableMapper.createDataAlignNoteLikeCountTempTable(tableNameSuffix);
            createTableMapper.createDataAlignNotePublishCountTempTable(tableNameSuffix);
        }

        XxlJobHelper.log("## 结束创建日增量数据表，日期: {}，分片={}/{}...", date, shardIndex, shardTotal);
    }
}
