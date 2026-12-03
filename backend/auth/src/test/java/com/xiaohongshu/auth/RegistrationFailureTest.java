package com.xiaohongshu.auth;

import com.xiaohongshu.auth.controller.RegistrationController;
import com.xiaohongshu.auth.service.RegistrationService;
import com.xiaohongshu.auth.service.RegistrationService.RegistrationUnavailableException;
import com.xiaohongshu.auth.service.VerificationCodeService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class RegistrationFailureTest {
    @Test void databaseFailureGivesSafeRetryInstructionsAndDoesNotReuseCode() {
        var codes = mock(VerificationCodeService.class);
        var registration = mock(RegistrationService.class);
        when(codes.consume("13800000000", "123456")).thenReturn(true, false);
        doThrow(new RegistrationUnavailableException("unavailable"))
                .when(registration).register(anyString(), anyString());
        var controller = new RegistrationController(codes, registration,
                mock(com.xiaohongshu.auth.service.AuthRateLimiter.class), new BCryptPasswordEncoder());
        var request = new RegistrationController.RegisterRequest("13800000000", "password123", "123456");

        var failed = controller.register(request);
        assertThat(failed.getStatusCode().value()).isEqualTo(503);
        assertThat(failed.getBody().getMessage()).contains("先尝试登录", "重新获取验证码");
        assertThat(controller.register(request).getStatusCode().value()).isEqualTo(400);
        verify(registration, times(1)).register(anyString(), anyString());
    }

    @Test void uncertainTransactionFailureAlsoProvidesRetryInstructions() {
        var codes = mock(VerificationCodeService.class);
        var registration = mock(RegistrationService.class);
        when(codes.consume(anyString(), anyString())).thenReturn(true);
        doThrow(new RegistrationUnavailableException("commit failed"))
                .when(registration).register(anyString(), anyString());
        var controller = new RegistrationController(codes, registration,
                mock(com.xiaohongshu.auth.service.AuthRateLimiter.class), new BCryptPasswordEncoder());
        assertThat(controller.register(new RegistrationController.RegisterRequest("13800000000", "password123", "123456"))
                .getStatusCode().value()).isEqualTo(503);
    }
}
