package com.xiaohongshu.auth;

import com.xiaohongshu.auth.controller.VerificationCodeController;
import com.xiaohongshu.auth.exception.GlobalExceptionHandler;
import com.xiaohongshu.auth.service.VerificationCodeService;
import com.xiaohongshu.common.Response;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class VerificationCodeControllerTest {
    @Test
    void allowsResendingWhenRateLimiterAllowsIt() throws Exception {
        var service = mock(VerificationCodeService.class);
        when(service.send(any())).thenReturn(Response.success());
        var mvc = MockMvcBuilders.standaloneSetup(new VerificationCodeController(service, mock(com.xiaohongshu.auth.service.AuthRateLimiter.class)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        var request = "{\"phone\":\"13800000001\"}";
        mvc.perform(post("/verification/code/send").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        mvc.perform(post("/verification/code/send").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        verify(service, times(2)).send(any());
    }
    @Test
    void rejectsInvalidOrMissingPhone() throws Exception {
        var service = mock(VerificationCodeService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new VerificationCodeController(service, mock(com.xiaohongshu.auth.service.AuthRateLimiter.class)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        for (String body : new String[]{"{}", "{\"phone\":\"\"}", "{\"phone\":\"1380000000\"}"}) {
            mvc.perform(post("/verification/code/send").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

}
