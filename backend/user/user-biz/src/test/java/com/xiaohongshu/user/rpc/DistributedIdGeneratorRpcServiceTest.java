package com.xiaohongshu.user.rpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.xiaohongshu.idgenerator.api.DistributedIdGeneratorClient;

import feign.FeignException;

class DistributedIdGeneratorRpcServiceTest {

    @Test
    void delegatesSegmentIdRequest() {
        DistributedIdGeneratorClient client = mock(DistributedIdGeneratorClient.class);
        when(client.getSegmentId("user")).thenReturn("10001");
        DistributedIdGeneratorRpcService service = new DistributedIdGeneratorRpcService(client);

        assertEquals("10001", service.getSegmentId("user"));
        verify(client).getSegmentId("user");
    }

    @Test
    void delegatesSnowflakeIdRequest() {
        DistributedIdGeneratorClient client = mock(DistributedIdGeneratorClient.class);
        when(client.getSnowflakeId("user")).thenReturn("1938839952900000001");
        DistributedIdGeneratorRpcService service = new DistributedIdGeneratorRpcService(client);

        assertEquals("1938839952900000001", service.getSnowflakeId("user"));
        verify(client).getSnowflakeId("user");
    }

    @Test
    void wrapsFeignFailureAndKeepsOriginalCause() {
        DistributedIdGeneratorClient client = mock(DistributedIdGeneratorClient.class);
        FeignException failure = mock(FeignException.class);
        when(client.getSnowflakeId("user")).thenThrow(failure);
        DistributedIdGeneratorRpcService service = new DistributedIdGeneratorRpcService(client);

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class, () -> service.getSnowflakeId("user"));

        assertEquals("Distributed ID Snowflake request failed", thrown.getMessage());
        assertSame(failure, thrown.getCause());
    }
}
