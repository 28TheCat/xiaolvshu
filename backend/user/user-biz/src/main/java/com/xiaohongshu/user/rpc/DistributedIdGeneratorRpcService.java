package com.xiaohongshu.user.rpc;

import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;
import feign.FeignException;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/** Encapsulates RPC calls to the distributed ID generator service. */
@Component
public class DistributedIdGeneratorRpcService {

    private final DistributedIdGeneratorClient client;

    public DistributedIdGeneratorRpcService(DistributedIdGeneratorClient client) {
        this.client = client;
    }

    public String getSegmentId(String key) {
        return invoke(() -> client.getSegmentId(key), "segment");
    }

    public String getSnowflakeId(String key) {
        return invoke(() -> client.getSnowflakeId(key), "Snowflake");
    }

    private static String invoke(Supplier<String> request, String generator) {
        try {
            return request.get();
        } catch (FeignException ex) {
            throw new IllegalStateException("Distributed ID " + generator + " request failed", ex);
        }
    }
}
