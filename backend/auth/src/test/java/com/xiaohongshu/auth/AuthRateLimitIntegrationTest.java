package com.xiaohongshu.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.auth.sms.SmsSender;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.client.UserLoginClient;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "auth.user-login-lookup-token=test-token")
@AutoConfigureMockMvc
class AuthRateLimitIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired StringRedisTemplate redis;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @MockitoBean SmsSender sender;
    @MockitoBean UserLoginClient userLoginClient;
    private static final String PHONE = "13855550000";
    @BeforeEach void clean() {
        var keys = redis.keys("auth:test-rate-limit:*");
        if (keys != null && !keys.isEmpty()) redis.delete(keys);
        redis.delete("verification_code:" + PHONE);
        for (int i = 0; i < 30; i++) redis.delete("verification_code:" + String.format("13855551%03d", i));
        jdbc.execute("CREATE TABLE IF NOT EXISTS t_user (id BIGINT PRIMARY KEY, phone VARCHAR(11), password VARCHAR(64), status TINYINT, is_deleted BIT, session_version BIGINT NOT NULL DEFAULT 0)");
    }
    private String body(Map<String, Object> fields) throws Exception { return json.writeValueAsString(fields); }
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request(String path, String ip, String body) {
        return post(path).with(r -> { r.setRemoteAddr(ip); return r; }).contentType(MediaType.APPLICATION_JSON).content(body);
    }
    @Test void codeDeletionDoesNotResetCooldownAndVerificationLimitIsShared() throws Exception {
        String send = body(Map.of("phone", PHONE));
        mvc.perform(request("/verification/code/send", "10.1.1.1", send)).andExpect(status().isOk());
        redis.opsForValue().set("verification_code:" + PHONE, "123456", Duration.ofMinutes(3));
        String bad = body(Map.of("phone", PHONE, "password", "password123", "code", "000000"));
        for (int i = 0; i < 5; i++) mvc.perform(request("/user/register", "10.1.1.1", bad)).andExpect(status().isBadRequest());
        assertThat(redis.hasKey("verification_code:" + PHONE)).isFalse();
        mvc.perform(request("/verification/code/send", "10.1.1.2", send)).andExpect(status().isTooManyRequests());
        String login = body(Map.of("phone", PHONE, "type", 1, "code", "123456"));
        mvc.perform(request("/user/login", "10.1.1.2", login)).andExpect(status().isTooManyRequests());
    }
    @Test void passwordLimitIsSharedAcrossEndpointsAndIps() throws Exception {
        var lookup = new UserLoginClient.PhoneLookup(PHONE);
        when(userLoginClient.findByPhone(anyString(), eq(lookup))).thenReturn(Response.success());
        String password = body(Map.of("phone", PHONE, "password", "wrong"));
        for (int i = 0; i < 5; i++) {
            mvc.perform(request("/user/doLogin", "10.1.2." + i, password))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errorCode").value("AUTH-20003"));
        }
        String login = body(Map.of("phone", PHONE, "password", "wrong", "type", 2));
        mvc.perform(request("/user/login", "10.1.2.9", login))
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.errorCode").value("AUTH-20007"));
        verify(userLoginClient, times(5)).findByPhone(anyString(), eq(lookup));
    }
    @Test void sendingFromOneIpIsLimitedAcrossPhones() throws Exception {
        for (int i = 0; i < 30; i++) {
            String phone = String.format("13855551%03d", i);
            mvc.perform(request("/verification/code/send", "10.1.3.1", body(Map.of("phone", phone)))).andExpect(status().isOk());
        }
        mvc.perform(request("/verification/code/send", "10.1.3.1", body(Map.of("phone", "13855551999"))))
                .andExpect(status().isTooManyRequests());
    }
    @Test void resendingReplacesThePreviousCode() throws Exception {
        String key = "verification_code:" + PHONE;
        String phoneLimitKey = "auth:test-rate-limit:send:phone:" + PHONE;
        mvc.perform(request("/verification/code/send", "10.1.4.1", body(Map.of("phone", PHONE))))
                .andExpect(status().isOk());
        redis.opsForValue().set(key, "old-code", Duration.ofMinutes(3));
        redis.delete(phoneLimitKey);

        var result = mvc.perform(request("/verification/code/send", "10.1.4.1", body(Map.of("phone", PHONE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").isString())
                .andReturn();

        String sentCode = json.readTree(result.getResponse().getContentAsString()).path("data").path("code").asText();
        assertThat(redis.opsForValue().get(key)).isEqualTo(sentCode);
        assertThat(redis.getExpire(key, java.util.concurrent.TimeUnit.SECONDS)).isBetween(1L, 180L);
    }
}
