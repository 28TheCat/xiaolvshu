package com.xiaohongshu.auth;

import com.xiaohongshu.auth.service.UserDataClient;
import com.xiaohongshu.auth.model.vo.user.UserLoginReqVO;
import com.xiaohongshu.auth.service.AuthRateLimiter;
import com.xiaohongshu.auth.service.RegistrationService;
import com.xiaohongshu.auth.service.UserSessionService;
import com.xiaohongshu.auth.service.VerificationCodeService;
import com.xiaohongshu.auth.service.impl.RegistrationServiceImpl;
import com.xiaohongshu.auth.service.impl.UserServiceImpl;
import com.xiaohongshu.user.api.client.UserRegistrationClient;
import com.xiaohongshu.user.api.UserRegistrationRequest;
import com.xiaohongshu.user.api.UserRegistrationResult;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class VerificationLoginRaceTest {
    private final UserDataClient users = mock(UserDataClient.class);
    private final VerificationCodeService codes = mock(VerificationCodeService.class);
    private final AuthRateLimiter rateLimiter = mock(AuthRateLimiter.class);
    private final UserRegistrationClient client = mock(UserRegistrationClient.class);
    private final UserSessionService sessions = mock(UserSessionService.class);
    private final UserServiceImpl service = new UserServiceImpl(users, codes, rateLimiter,
            new RegistrationServiceImpl(client, "secret"), sessions, mock(PasswordEncoder.class));
    private final UserLoginReqVO request = UserLoginReqVO.builder().phone("13800000000").code("123456").type(1).build();
    private final UserRegistrationRequest rpcRequest = new UserRegistrationRequest(request.getPhone(), null);

    @Test void existingAccountReturnedByUserServiceCanLogIn() {
        when(codes.consume(request.getPhone(), request.getCode())).thenReturn(true);
        when(client.register("secret", rpcRequest)).thenReturn(new UserRegistrationResult(42L, true));
        when(users.findSessionVersion(42L)).thenReturn(3L);
        when(sessions.login(42L, 3L)).thenReturn("token");

        var response = service.loginAndRegister(request);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().getData()).isEqualTo("token");
        verify(users).findSessionVersion(42L);
    }

    @Test void registrationRpcFailureDoesNotIssueSession() {
        when(codes.consume(request.getPhone(), request.getCode())).thenReturn(true);
        when(client.register("secret", rpcRequest)).thenThrow(mock(FeignException.ServiceUnavailable.class));

        assertThat(service.loginAndRegister(request).getStatusCode().value()).isEqualTo(503);
        verifyNoInteractions(users, sessions);
    }
}
