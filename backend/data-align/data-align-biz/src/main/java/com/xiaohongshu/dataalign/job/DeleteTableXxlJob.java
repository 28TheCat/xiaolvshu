package com.xiaohongshu.dataalign.job;

import com.xiaohongshu.dataalign.constant.TableConstants;
import com.xiaohongshu.dataalign.domain.mapper.DeleteTableMapper;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import jakarta.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 日增量数据对齐临时表清理任务。
 *
 * <p>定期清理已完成对齐的历史日增量临时表，释放数据库存储空间，同时保留当日正在写入的表。
 */
@Component
public class DeleteTableXxlJob {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TABLE_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 临时表分片总数。 */
    @Value("${table.shards}")
    private int tableShards;

    @Resource
    private DeleteTableMapper deleteTableMapper;

    /**
     * 删除最近一个月内的历史日增量临时表（保留当日表）。
     *
     * <p>若配置的 {@code tableShards <= 0}，则标记任务失败并提前终止。
     */
    @XxlJob("deleteTableJobHandler")
    public void deleteTableJobHandler() {
        if (tableShards <= 0) {
            String message = "日增量表分片数必须大于 0，实际值=" + tableShards;
            XxlJobHelper.log(message);
            XxlJobHelper.handleFail(message);
            return;
        }

        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        LocalDate endDate = today.minusMonths(1);
        XxlJobHelper.log("## 开始删除最近一个月的日增量临时表，保留今日表，分片数={}", tableShards);

        for (LocalDate date = today.minusDays(1); date.isAfter(endDate); date = date.minusDays(1)) {
            String formattedDate = date.format(TABLE_DATE_FORMATTER);
            for (int hashKey = 0; hashKey < tableShards; hashKey++) {
                String suffix = TableConstants.buildTableNameSuffix(formattedDate, hashKey);
                XxlJobHelper.log("删除日增量临时表，表后缀={}", suffix);
                // Relation tables stay available for late events; reconciliation drains their rows.
                deleteTableMapper.deleteDataAlignNoteCollectCountTempTable(suffix);
                deleteTableMapper.deleteDataAlignUserCollectCountTempTable(suffix);
                deleteTableMapper.deleteDataAlignUserLikeCountTempTable(suffix);
                deleteTableMapper.deleteDataAlignNoteLikeCountTempTable(suffix);
                deleteTableMapper.deleteDataAlignNotePublishCountTempTable(suffix);
            }
        }

        XxlJobHelper.log("## 结束删除最近一个月的日增量临时表");
    }
}
