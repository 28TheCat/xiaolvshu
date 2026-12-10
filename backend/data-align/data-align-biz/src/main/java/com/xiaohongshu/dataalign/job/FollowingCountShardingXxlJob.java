package com.xiaohongshu.dataalign.job;

import com.xiaohongshu.dataalign.constant.TableConstants;
import com.xiaohongshu.dataalign.domain.data.UserFollowingCountDO;
import com.xiaohongshu.dataalign.domain.mapper.UserCountMapper;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Reconciles changed following and fans totals, including late arrivals on past dates. */
@Component
public class FollowingCountShardingXxlJob {

    private static final Logger log = LoggerFactory.getLogger(FollowingCountShardingXxlJob.class);
    private static final int BATCH_SIZE = 1000;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Pattern TABLE_SUFFIX = Pattern.compile("[0-9]{8}_[0-9]{1,10}");

    private final UserCountMapper mapper;
    private final StringRedisTemplate redis;
    private final TransactionTemplate transactions;

    public FollowingCountShardingXxlJob(UserCountMapper mapper, StringRedisTemplate redis,
            TransactionTemplate transactions) {
        this.mapper = mapper;
        this.redis = redis;
        this.transactions = transactions;
    }

    /** Uses the existing handler name. A yyyyMMdd parameter selects one date for replay. */
    @XxlJob("followingCountShardingJobHandler")
    public void followingCountShardingJobHandler() {
        int shardIndex = XxlJobHelper.getShardIndex();
        int shardTotal = XxlJobHelper.getShardTotal();
        if (shardTotal <= 0 || shardIndex < 0 || shardIndex >= shardTotal) {
            XxlJobHelper.handleFail("XXL-JOB 分片参数无效: " + shardIndex + "/" + shardTotal);
            return;
        }

        try {
            String parameter = XxlJobHelper.getJobParam();
            String date = parameter == null || parameter.isBlank() ? null : parameter.trim();
            if (date != null) {
                if (!date.matches("[0-9]{8}")) {
                    throw new IllegalArgumentException("XXL-JOB 参数应为 yyyyMMdd 日期");
                }
                LocalDate.parse(date, DATE_FORMAT);
            }
            String throughDate = date == null
                    ? LocalDate.now(TableConstants.BUSINESS_ZONE).minusDays(1).format(DATE_FORMAT) : date;
            scan(false, date, throughDate, shardIndex, shardTotal);
            scan(true, date, throughDate, shardIndex, shardTotal);
        } catch (Exception failure) {
            log.error("用户关系日增量对账失败，执行器分片={}/{}", shardIndex, shardTotal, failure);
            XxlJobHelper.handleFail("用户关系日增量对账失败: " + failure.getMessage());
        }
    }

    private void scan(boolean fans, String fromDate, String throughDate, int shardIndex, int shardTotal) {
        for (String suffix : mapper.listRelationCountTableSuffixes(fans, fromDate, throughDate)) {
            if (!TABLE_SUFFIX.matcher(suffix).matches()) {
                throw new IllegalStateException("无效的用户关系日增量表后缀: " + suffix);
            }
            long tableShard = Long.parseLong(suffix.substring(9));
            if (tableShard % shardTotal != shardIndex) {
                continue;
            }
            int processed = 0;
            int batchSize;
            do {
                batchSize = transactions.execute(status -> reconcileBatch(fans, suffix));
                processed += batchSize;
            } while (batchSize > 0);
            if (processed > 0) {
                XxlJobHelper.log("{}日增量对账完成，表后缀={}，用户数={}", fans ? "粉丝数" : "关注数", suffix, processed);
            }
        }
    }

    private int reconcileBatch(boolean fans, String suffix) {
        List<UserFollowingCountDO> batch = mapper.lockRelationCountTempBatch(fans, suffix, BATCH_SIZE);
        if (batch.isEmpty()) {
            return 0;
        }
        List<Long> userIds = batch.stream().map(UserFollowingCountDO::getUserId).toList();
        List<UserFollowingCountDO> counts = mapper.countRelationsForUsers(fans, userIds);
        mapper.upsertRelationCounts(fans, counts);
        String cacheField = fans ? "fansTotal" : "followingTotal";
        for (UserFollowingCountDO count : counts) {
            redis.opsForHash().put("count:user:" + count.getUserId(), cacheField, count.getTotal().toString());
        }
        mapper.deleteRelationCountTempBatch(fans, suffix, batch.stream().map(UserFollowingCountDO::getId).toList());
        return batch.size();
    }
}
