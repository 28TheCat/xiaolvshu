package com.xiaohongshu.user.rpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.UserFeignApi;
import com.xiaohongshu.user.model.dto.req.FindUserByIdReqDTO;
import com.xiaohongshu.user.model.dto.rsp.FindUserByIdRspDTO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class UserRpcServiceTest {
    @Test
    void sendsUserIdAndReturnsSuccessfulData() {
        UserFeignApi client = mock(UserFeignApi.class);
        FindUserByIdRspDTO expected = new FindUserByIdRspDTO(42L, "昵称", "avatar.png");
        when(client.findById(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(Response.success(expected));
        UserRpcService service = new UserRpcService(client);

        assertSame(expected, service.findById("Bearer test-token", 42L));

        ArgumentCaptor<FindUserByIdReqDTO> request = ArgumentCaptor.forClass(FindUserByIdReqDTO.class);
        verify(client).findById(org.mockito.ArgumentMatchers.eq("Bearer test-token"), request.capture());
        assertEquals(42L, request.getValue().getId());
    }

    @Test
    void returnsNullForNullOrFailedResponse() {
        UserFeignApi client = mock(UserFeignApi.class);
        when(client.findById(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(null)
                .thenReturn(Response.fail());
        UserRpcService service = new UserRpcService(client);

        assertNull(service.findById("Bearer test-token", 42L));
        assertNull(service.findById("Bearer test-token", 42L));
    }
}
