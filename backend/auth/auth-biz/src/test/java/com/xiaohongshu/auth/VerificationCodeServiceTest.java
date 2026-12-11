package com.xiaohongshu.auth;

import com.xiaohongshu.auth.sms.AsyncSmsDispatchService;
import com.xiaohongshu.auth.model.vo.verificationcode.SendVerificationCodeReqVO;
import com.xiaohongshu.auth.service.impl.VerificationCodeServiceImpl;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class VerificationCodeServiceTest {
    @Test
    void replacesPreviousCodeAndRefreshesThreeMinuteExpiry() {
        var redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> values = mock(ValueOperations.class);
        var smsDispatch = mock(AsyncSmsDispatchService.class);
        when(smsDispatch.isAvailable()).thenReturn(true);
        when(redis.opsForValue()).thenReturn(values);
        var service = new VerificationCodeServiceImpl(redis, smsDispatch);
        var request = new SendVerificationCodeReqVO("13800000001");
        var response = service.send(request);
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getData()).isNull();
        assertThat(service.send(request).isSuccess()).isTrue();

        var storedCodes = ArgumentCaptor.forClass(String.class);
        var sentCodes = ArgumentCaptor.forClass(String.class);
        verify(values, times(2)).set(eq("verification_code:13800000001"), storedCodes.capture(), eq(Duration.ofMinutes(3)));
        verify(smsDispatch, times(2)).send(eq("13800000001"), sentCodes.capture(), eq("verification_code:13800000001"));
        assertThat(storedCodes.getAllValues()).containsExactlyElementsOf(sentCodes.getAllValues());
        assertThat(storedCodes.getAllValues()).allMatch(code -> code.matches("[0-9]{6}"));
    }

    @Test
    void rejectsSendingWhenSmsIsUnavailableWithoutWritingACode() {
        var redis = mock(StringRedisTemplate.class);
        var smsDispatch = mock(AsyncSmsDispatchService.class);
        var service = new VerificationCodeServiceImpl(redis, smsDispatch);

        assertThatThrownBy(() -> service.send(new SendVerificationCodeReqVO("13800000001")))
                .isInstanceOf(com.xiaohongshu.common.BizException.class)
                .hasMessage("短信服务暂不可用");
        verifyNoInteractions(redis);
        verify(smsDispatch).isAvailable();
        verifyNoMoreInteractions(smsDispatch);
    }
}
