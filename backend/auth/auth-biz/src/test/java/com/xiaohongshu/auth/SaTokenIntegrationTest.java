package com.xiaohongshu.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.common.Response;
import com.xiaohongshu.user.api.UserLoginInfo;
import com.xiaohongshu.user.api.client.UserLoginClient;
import feign.FeignException;
import static org.mockito.Mockito.mock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "auth.user-login-lookup-token=test-token",
})
@AutoConfigureMockMvc
class SaTokenIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired org.springframework.data.redis.core.StringRedisTemplate redis;
    @MockitoBean UserLoginClient userLoginClient;

    @BeforeEach
    void prepareUsers() {
        var limits = redis.keys("auth:test-rate-limit:*");
        if (limits != null && !limits.isEmpty()) redis.delete(limits);
        jdbc.execute("CREATE TABLE IF NOT EXISTS t_user (id BIGINT PRIMARY KEY, phone VARCHAR(11), password VARCHAR(64), status TINYINT, is_deleted BIT, session_version BIGINT NOT NULL DEFAULT 0)");
        jdbc.update("DELETE FROM t_user");
        String hash = new BCryptPasswordEncoder().encode("test-password");
        jdbc.update("INSERT INTO t_user (id, phone, password, status, is_deleted) VALUES (1, ?, ?, 0, 0), (2, ?, ?, 1, 0), (3, ?, NULL, 0, 0), (4, ?, ?, 0, 1)",
                "13800000001", hash, "13800000002", hash, "13800000003", "13800000004", hash);
        when(userLoginClient.findByPhone(eq("test-token"), any())).thenAnswer(invocation -> {
            UserLoginClient.PhoneLookup request = invocation.getArgument(1);
            var matches = jdbc.query(
                    "SELECT id, phone, password, session_version FROM t_user WHERE phone = ? AND status = 0 AND is_deleted = 0",
                    (row, index) -> new UserLoginInfo(row.getLong("id"), row.getString("phone"),
                            row.getString("password"), row.getLong("session_version")),
                    request.phone());
            return Response.success(matches.isEmpty() ? null : matches.get(0));
        });
        when(userLoginClient.findSessionVersion(eq("test-token"), any())).thenAnswer(invocation -> {
            UserLoginClient.VersionLookup request = invocation.getArgument(1);
            var versions = jdbc.query(
                    "SELECT session_version FROM t_user WHERE id = ? AND (? OR (status = 0 AND is_deleted = 0))",
                    (row, index) -> row.getLong(1), request.id(), request.includeInactive());
            return Response.success(versions.isEmpty() ? null : versions.get(0));
        });
    }

    @Test void passwordLoginReturnsUnavailableWhenUserLookupFails() throws Exception {
        var lookup = new UserLoginClient.PhoneLookup("13800000001");
        when(userLoginClient.findByPhone("test-token", lookup))
                .thenThrow(mock(FeignException.ServiceUnavailable.class));
        String login = body("13800000001", "test-password");
        mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void rejectsVerifiedPasswordIfTheSessionVersionHasChanged() throws Exception {
        when(userLoginClient.findSessionVersion("test-token", new UserLoginClient.VersionLookup(1, false)))
                .thenReturn(Response.success(1L));

        mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON)
                        .content(body("13800000001", "test-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    private String body(String phone, String password) throws Exception {
        return objectMapper.writeValueAsString(java.util.Map.of("phone", phone, "password", password));
    }

    @Test
    void browserCanOpenLoginPage() throws Exception {
        mvc.perform(get("/user/doLogin")).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }

    @Test
    void authenticatesDatabaseUserAndChecksToken() throws Exception {
        mvc.perform(get("/user/isLogin")).andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false));
        String response = mvc.perform(post("/user/doLogin").header("Authorization", "Bearer stale-token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("13800000001", "test-password"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(response).path("data").asText();
        assertThat(token).matches("[0-9a-fA-F-]{36}");
        mvc.perform(get("/user/isLogin").header("satoken", token)).andExpect(status().isOk()).andExpect(jsonPath("$.data").value(true));
        mvc.perform(get("/user/isLogin").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(true));
        mvc.perform(get("/user/isLogin").header("Authorization", "Basic invalid").header("satoken", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false));
        mvc.perform(get("/user/isLogin").param("satoken", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false));
        String tampered = token + "-tampered";
        mvc.perform(get("/user/isLogin").header("satoken", tampered)).andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false));
    }

    @Test
    void authenticatesFormUrlEncodedLogin() throws Exception {
        mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("phone", "13800000001").param("password", "test-password"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isNotEmpty());
    }

    @Test
    void logoutInvalidatesOnlyTheCurrentToken() throws Exception {
        mvc.perform(post("/user/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_401"));
        String firstResponse = mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON)
                .content(body("13800000001", "test-password"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String secondResponse = mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON)
                .content(body("13800000001", "test-password"))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String firstToken = objectMapper.readTree(firstResponse).path("data").asText();
        String secondToken = objectMapper.readTree(secondResponse).path("data").asText();
        assertThat(firstToken).isNotBlank().isNotEqualTo(secondToken);
        mvc.perform(post("/user/logout").header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(true));
        mvc.perform(post("/user/logout").header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("COMMON_401"));
        mvc.perform(get("/user/isLogin").header("satoken", firstToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(false));
        mvc.perform(get("/user/isLogin").header("satoken", secondToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void rejectsInvalidDisabledAndDeletedUsers() throws Exception {
        for (String phone : new String[]{"13800000001", "13800000002", "13800000004", "13800000005"}) {
            String password = phone.endsWith("01") ? "wrong" : "test-password";
            mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(body(phone, password)))
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.success").value(false));
        }
    }

    @Test
    void directsPasswordlessUsersToVerificationLogin() throws Exception {
        mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON)
                        .content(body("13800000003", "test-password")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("AUTH-20009"));
    }
}
