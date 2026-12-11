package com.xiaohongshu.comment.rpc;

import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import feign.FeignException;
import org.springframework.stereotype.Component;

/** 评论 ID 分布式生成服务适配器。 */
@Component
public class DistributedIdGeneratorRpcService {
    private static final String COMMENT_ID_KEY = "xiaohongshu-comment";

    private final DistributedIdGeneratorClient client;

    public DistributedIdGeneratorRpcService(DistributedIdGeneratorClient client) {
        this.client = client;
    }

    /** 生成正向 64 位评论 ID。 */
    public long nextCommentId() {
        try {
            String value = client.getSnowflakeId(COMMENT_ID_KEY);
            if (value == null || !value.matches("[1-9][0-9]{0,18}")) {
                throw new IllegalStateException("Distributed ID service returned an invalid comment ID");
            }
            return Long.parseLong(value);
        } catch (FeignException exception) {
            throw new IllegalStateException("Distributed ID Snowflake request failed", exception);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Distributed ID service returned a comment ID outside the long range",
                    exception);
        }
    }
}
