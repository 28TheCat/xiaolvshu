package com.xiaohongshu.note.rpc;

import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import feign.FeignException;
import org.springframework.stereotype.Component;

/** 封装分布式 ID 服务调用及笔记 ID 格式校验。 */
@Component
public class DistributedIdGeneratorRpcService {
    /** 笔记业务使用的 Snowflake 序列标识。 */
    private static final String NOTE_ID_KEY = "xiaohongshu-note";

    private final DistributedIdGeneratorClient client;

    /** 创建分布式 ID 服务 RPC 适配器。 */
    public DistributedIdGeneratorRpcService(DistributedIdGeneratorClient client) {
        this.client = client;
    }

    /** 申请下一个笔记 ID，并校验其为正向 64 位整数。 */
    public long nextNoteId() {
        try {
            String value = client.getSnowflakeId(NOTE_ID_KEY);
            if (value == null || !value.matches("[1-9][0-9]{0,18}")) {
                throw new IllegalStateException("Distributed ID service returned an invalid note ID");
            }
            return Long.parseLong(value);
        } catch (FeignException exception) {
            throw new IllegalStateException("Distributed ID Snowflake request failed", exception);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("Distributed ID service returned a note ID outside the long range",
                    exception);
        }
    }
}
