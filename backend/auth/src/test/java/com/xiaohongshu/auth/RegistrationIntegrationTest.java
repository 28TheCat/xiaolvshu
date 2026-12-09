package com.xiaohongshu.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.user.UserServiceApplication;
import com.xiaohongshu.user.registration.XiaohongshuIdGenerator;
import com.sun.net.httpserver.HttpServer;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import com.xiaohongshu.common.constant.GlobalConstants;
import java.time.Duration;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = AuthServiceApplication.class, properties = {
        "auth.user-login-lookup-token=test-token", "sa-token.token-name=Authorization"
})
@AutoConfigureMockMvc
@org.springframework.context.annotation.Import(RegistrationIntegrationTest.PermissionTestConfig.class)
class RegistrationIntegrationTest {
    private static final String PHONE = "13987654321", KEY = "verification_code:" + PHONE;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @Autowired StringRedisTemplate redis;
    @Autowired com.xiaohongshu.auth.config.DatabaseStpInterface stp;
    private static final String REGISTRATION_SECRET = "registration-integration-test-key";
    private static ServletWebServerApplicationContext userServer;
    private static HttpServer idGeneratorServer;
    private static final AtomicLong snowflakeIds = new AtomicLong(9999);

    @DynamicPropertySource
    static void userServiceProperties(DynamicPropertyRegistry registry) {
        int idGeneratorPort = startIdGeneratorServer();
        userServer = (ServletWebServerApplicationContext) new SpringApplicationBuilder(UserServiceApplication.class).run(
                "--spring.config.location=optional:classpath:/registration-user-test.yml",
                "--server.port=0", "--server.address=127.0.0.1",
                "--sa-token.token-name=Authorization",
                "--spring.cloud.nacos.discovery.enabled=false",
                "--spring.cloud.nacos.config.enabled=false",
                "--spring.cloud.nacos.config.import-check.enabled=false",
                "--spring.datasource.url=jdbc:h2:mem:auth_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--mybatis.mapper-locations=classpath*:mapper/**/*.xml",
                "--mybatis.configuration.map-underscore-to-camel-case=true",
                "--spring.data.redis.host=${REDIS_HOST:127.0.0.1}",
                "--spring.data.redis.port=${REDIS_PORT:6379}",
                "--spring.data.redis.password=${REDIS_PASSWORD:qwe123!@#}",
                "--spring.data.redis.database=${REDIS_DATABASE:0}",
                "--id-generator.url=http://127.0.0.1:" + idGeneratorPort,
                "--user.login-lookup-token=test-token",
                "--user.role-permission-sync.enabled=false",
                "--user.password-rpc-secret=test-password-rpc-secret",
                "--USER_REGISTRATION_SECRET=" + REGISTRATION_SECRET);
        registry.add("auth.user-url", () -> "http://127.0.0.1:" + userServer.getWebServer().getPort());
        registry.add("USER_REGISTRATION_SECRET", () -> REGISTRATION_SECRET);
    }

    @AfterAll
    static void stopUserService() {
        if (userServer != null) {
            userServer.close();
        }
        if (idGeneratorServer != null) {
            idGeneratorServer.stop(0);
            idGeneratorServer = null;
        }
    }

    private static int startIdGeneratorServer() {
        if (idGeneratorServer == null) {
            try {
                idGeneratorServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            } catch (IOException ex) {
                throw new IllegalStateException("Could not start the test ID generator", ex);
            }
            idGeneratorServer.createContext("/api/snowflake/get/", exchange -> {
                byte[] response = Long.toString(snowflakeIds.incrementAndGet()).getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                exchange.sendResponseHeaders(200, response.length);
                try (var output = exchange.getResponseBody()) {
                    output.write(response);
                }
            });
            idGeneratorServer.start();
        }
        return idGeneratorServer.getAddress().getPort();
    }

    private XiaohongshuIdGenerator idGenerator() {
        return userServer.getBean(XiaohongshuIdGenerator.class);
    }
    @org.springframework.boot.test.context.TestConfiguration
    static class PermissionTestConfig {
        @org.springframework.context.annotation.Bean PermissionEndpoint permissionEndpoint() { return new PermissionEndpoint(); }
    }
    @org.springframework.web.bind.annotation.RestController
    static class PermissionEndpoint {
        @cn.dev33.satoken.annotation.SaCheckPermission("note:publish")
        @org.springframework.web.bind.annotation.GetMapping("/test/permission/note")
        public String note() { return "ok"; }
        @cn.dev33.satoken.annotation.SaCheckPermission("admin:manage")
        @org.springframework.web.bind.annotation.GetMapping("/test/permission/admin")
        public String admin() { return "ok"; }
    }
    @BeforeEach void setup() {
        jdbc.execute("DROP TABLE IF EXISTS t_user_role_rel");
        jdbc.execute("DROP TABLE IF EXISTS t_role_permission_rel");
        jdbc.execute("DROP TABLE IF EXISTS t_permission");
        jdbc.execute("DROP TABLE IF EXISTS t_role");
        jdbc.execute("DROP TABLE IF EXISTS t_user");
        jdbc.execute("CREATE TABLE t_user (id BIGINT AUTO_INCREMENT PRIMARY KEY, xiaohongshu_id VARCHAR(15) NOT NULL UNIQUE, nickname VARCHAR(24) NOT NULL, avatar VARCHAR(255), background_img VARCHAR(255), introduction VARCHAR(255), phone VARCHAR(11) NOT NULL UNIQUE, password VARCHAR(64), status TINYINT DEFAULT 0, is_deleted BIT DEFAULT 0, session_version BIGINT NOT NULL DEFAULT 0)");
        jdbc.execute("CREATE TABLE t_role (id BIGINT PRIMARY KEY, role_key VARCHAR(32) UNIQUE, status TINYINT NOT NULL DEFAULT 0, is_deleted BIT NOT NULL DEFAULT 0)");
        jdbc.execute("CREATE TABLE t_permission (id BIGINT PRIMARY KEY, permission_key VARCHAR(64) UNIQUE, status TINYINT NOT NULL DEFAULT 0, is_deleted BIT NOT NULL DEFAULT 0)");
        jdbc.execute("CREATE TABLE t_user_role_rel (id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT, role_id BIGINT, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, is_deleted BIT NOT NULL DEFAULT 0)");
        jdbc.execute("CREATE TABLE t_role_permission_rel (id BIGINT AUTO_INCREMENT PRIMARY KEY, role_id BIGINT, permission_id BIGINT, create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, is_deleted BIT NOT NULL DEFAULT 0)");
        jdbc.execute("INSERT INTO t_role (id, role_key) VALUES (1, 'admin'), (42, 'normal_user')");
        jdbc.execute("INSERT INTO t_permission (id, permission_key) VALUES (1, 'note:publish'), (2, 'comment:publish'), (3, 'admin:diagnostics')");
        jdbc.execute("INSERT INTO t_role_permission_rel (role_id, permission_id) VALUES (42, 1), (42, 2), (1, 3)");
        redis.delete(java.util.List.of(KEY, KEY + ":attempts"));
        var limits = redis.keys("auth:test-rate-limit:*");
        if (limits != null && !limits.isEmpty()) redis.delete(limits);
    }
    @AfterEach void cleanup() { redis.delete(java.util.List.of(KEY, KEY + ":attempts")); jdbc.execute("DROP TABLE t_user"); }
    private String body(String code) throws Exception { return json.writeValueAsString(Map.of("phone", PHONE, "password", "password123", "code", code)); }
    private void code() { redis.opsForValue().set(KEY, "123456", Duration.ofMinutes(3)); }
    @Test void snowflakeIdsArePositiveAndDistinct() {
        String first = idGenerator().nextId();
        String second = idGenerator().nextId();

        assertThat(first).matches("[1-9][0-9]{0,18}");
        assertThat(second).matches("[1-9][0-9]{0,18}").isNotEqualTo(first);
    }

    @Test void concurrentAllocationProducesDistinctIds() throws Exception {
        var pool = java.util.concurrent.Executors.newFixedThreadPool(4);
        try {
            var tasks = java.util.stream.IntStream.range(0, 12)
                .<java.util.concurrent.Callable<String>>mapToObj(i -> () -> idGenerator().nextId()).toList();
            var results = pool.invokeAll(tasks);
            var ids = new java.util.HashSet<String>();
            for (var result : results) ids.add(result.get());
            assertThat(ids).hasSize(12).allMatch(id -> id.matches("[1-9][0-9]{0,18}"));
        } finally { pool.shutdownNow(); }
    }
    @Test void registrationAndLogin() throws Exception {
        code();
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("123456"))).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        Long userId = jdbc.queryForObject("SELECT id FROM t_user WHERE phone = ?", Long.class, PHONE);
        assertThat(jdbc.queryForObject("SELECT role_id FROM t_user_role_rel WHERE user_id = ? AND is_deleted = 0", Long.class, userId)).isEqualTo(42L);
        assertThat(redis.opsForValue().get("user:roles:" + userId)).isEqualTo("normal_user");
        assertThat(stp.getRoleList(userId, "login")).containsExactly("normal_user");
        assertThat(stp.getPermissionList(userId, "login")).containsExactlyInAnyOrder("note:publish", "comment:publish");
        String hash = jdbc.queryForObject("SELECT password FROM t_user WHERE phone = ?", String.class, PHONE);
        assertThat(new BCryptPasswordEncoder().matches("password123", hash)).isTrue();
        mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("phone", PHONE, "password", "password123")))).andExpect(status().isOk()).andExpect(jsonPath("$.data").isNotEmpty());
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("123456"))).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("AUTH-20001"));
        code();
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("123456"))).andExpect(status().isConflict()).andExpect(jsonPath("$.errorCode").value("AUTH-20006"));
    }
    @Test void invalidAttemptsInvalidateCode() throws Exception {
        code();
        for (int i = 0; i < 5; i++) mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("000000"))).andExpect(status().isBadRequest());
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("123456"))).andExpect(status().isTooManyRequests());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user", Integer.class)).isZero();
    }

    @Test void passwordLoginReturnsOnlyTheAuthenticatedUsersPublicProfile() throws Exception {
        String hash = new BCryptPasswordEncoder().encode("password123");
        jdbc.update("INSERT INTO t_user (xiaohongshu_id, nickname, avatar, phone, password) VALUES (?, ?, ?, ?, ?)",
                "10001", "登录用户", "https://example.com/avatar.png", PHONE, hash);
        jdbc.update("INSERT INTO t_user (xiaohongshu_id, nickname, phone) VALUES (?, ?, ?)",
                "10002", "另一位用户", "13987654322");

        assertThat(profileResponse(null).statusCode()).isEqualTo(401);
        String login = json.writeValueAsString(Map.of("phone", PHONE, "type", 2, "password", "password123"));
        String response = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String authorization = "Bearer " + json.readTree(response).path("data").asText();
        var profile = profileResponse(authorization);
        assertThat(profile.statusCode()).isEqualTo(200);
        var directPasswordUpdate = java.net.http.HttpRequest.newBuilder(userUri("/user/password/update"))
                .header("Authorization", authorization)
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString("{}")).build();
        assertThat(java.net.http.HttpClient.newHttpClient()
                .send(directPasswordUpdate, java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode())
                .isEqualTo(404);
        var data = json.readTree(profile.body()).path("data");
        assertThat(data.path("user_id").asText()).isEqualTo("10001");
        assertThat(data.path("nickname").asText()).isEqualTo("登录用户");
        assertThat(data.path("avatar").asText()).isEqualTo("https://example.com/avatar.png");
        assertThat(data.has("password")).isFalse();
        assertThat(data.has("phone")).isFalse();
        mvc.perform(get("/me").header("Authorization", authorization)).andExpect(status().isNotFound());
        mvc.perform(post("/user/logout").header("Authorization", authorization)).andExpect(status().isOk());
        assertThat(profileResponse(authorization).statusCode()).isEqualTo(401);
    }

    private java.net.http.HttpResponse<String> profileResponse(String authorization) throws Exception {
        var request = java.net.http.HttpRequest.newBuilder(userUri("/user/me?user_id=10002"));
        if (authorization != null) request.header("Authorization", authorization);
        return java.net.http.HttpClient.newHttpClient()
                .send(request.build(), java.net.http.HttpResponse.BodyHandlers.ofString());
    }

    private java.net.URI userUri(String path) {
        return java.net.URI.create("http://127.0.0.1:" + userServer.getWebServer().getPort() + path);
    }

    @Test void loginSupportsBothTypesAndRejectsBadRequests() throws Exception {
        String hash = new BCryptPasswordEncoder().encode("password123");
        jdbc.update("INSERT INTO t_user (xiaohongshu_id, nickname, phone, password) VALUES (?, ?, ?, ?)", "login-id", "test", PHONE, hash);
        String passwordLogin = json.writeValueAsString(Map.of("phone", PHONE, "password", "password123", "type", 2));
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(passwordLogin)).andExpect(status().isOk()).andExpect(jsonPath("$.data").isNotEmpty());
        String codeLogin = json.writeValueAsString(Map.of("phone", PHONE, "code", "123456", "type", 1));
        code();
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(codeLogin)).andExpect(status().isOk()).andExpect(jsonPath("$.data").isNotEmpty());
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(codeLogin)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errorCode").value("AUTH-20001"));
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("phone", PHONE, "type", 3))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("AUTH-20002"));
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("phone", PHONE))))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errorCode").value("AUTH-20002"));
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("phone", PHONE, "type", 2)))).andExpect(status().isBadRequest());
        String wrongPassword = json.writeValueAsString(Map.of("phone", PHONE, "password", "wrong-password", "type", 2));
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(wrongPassword))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errorCode").value("AUTH-20004"));
        jdbc.update("UPDATE t_user SET status = 1 WHERE phone = ?", PHONE);
        code();
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(codeLogin)).andExpect(status().isUnauthorized());
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(passwordLogin))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.errorCode").value("AUTH-20003"));
    }

    @Test void verificationLoginRegistersNewUserAndAssignsRole() throws Exception {
        String login = json.writeValueAsString(Map.of("phone", PHONE, "code", "123456", "type", 1));
        code();
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(login))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data").isNotEmpty());
        Long id = jdbc.queryForObject("SELECT id FROM t_user WHERE phone = ? AND password IS NULL", Long.class, PHONE);
        String xiaohongshuId = jdbc.queryForObject("SELECT xiaohongshu_id FROM t_user WHERE id = ?", String.class, id);
        assertThat(xiaohongshuId).matches("[1-9][0-9]{0,18}");
        assertThat(jdbc.queryForObject("SELECT nickname FROM t_user WHERE id = ?", String.class, id)).isEqualTo("小红薯" + xiaohongshuId);
        assertThat(stp.getRoleList(id, "login")).containsExactly("normal_user");
        code();
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(login)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user", Integer.class)).isEqualTo(1);
    }

    @Test void passwordLifecycleRequiresProofAndInvalidatesSessions() throws Exception {
        code();
        var login = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("phone", PHONE, "code", "123456", "type", 1))))
            .andExpect(status().isOk()).andReturn();
        String token = json.readTree(login.getResponse().getContentAsString()).get("data").asText();
        new org.springframework.transaction.support.TransactionTemplate(transactions).executeWithoutResult(transaction -> {
            Long userId = jdbc.queryForObject("SELECT id FROM t_user WHERE phone = ? FOR UPDATE", Long.class, PHONE);
            assertThat(userId).isNotNull();
            assertThat(jdbc.update("UPDATE t_user SET password = ?, session_version = session_version + 1 WHERE id = ?",
                    "temporary-hash", userId)).isEqualTo(1);
            assertThat(jdbc.queryForObject("SELECT session_version FROM t_user WHERE id = ?", Long.class, userId)).isEqualTo(1L);
            transaction.setRollbackOnly();
        });
        Long userId = jdbc.queryForObject("SELECT id FROM t_user WHERE phone = ?", Long.class, PHONE);
        assertThat(jdbc.queryForObject("SELECT password FROM t_user WHERE id = ?", String.class, userId)).isNull();
        assertThat(jdbc.queryForObject("SELECT session_version FROM t_user WHERE id = ?", Long.class, userId)).isZero();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());
        String set = json.writeValueAsString(Map.of("password", "password123", "code", "123456"));
        mvc.perform(post("/user/password/set").header(GlobalConstants.USER_ID_HEADER, userId)
            .contentType(MediaType.APPLICATION_JSON).content(set)).andExpect(status().isUnauthorized());
        code();
        mvc.perform(post("/user/password/set").header("Authorization", "Bearer " + token)
            .header(GlobalConstants.USER_ID_HEADER, userId + 1)
            .contentType(MediaType.APPLICATION_JSON).content(set)).andExpect(status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        assertThat(cn.dev33.satoken.stp.StpUtil.getLoginIdByToken(token)).isNotNull();
        assertThat(jdbc.queryForObject("SELECT session_version FROM t_user WHERE id = ?", Long.class, userId)).isEqualTo(1);
        String passwordLogin = json.writeValueAsString(Map.of("phone", PHONE, "password", "password123"));
        var logged = mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(passwordLogin)).andExpect(status().isOk()).andReturn();
        token = json.readTree(logged.getResponse().getContentAsString()).get("data").asText();
        String badChange = json.writeValueAsString(Map.of("oldPassword", "incorrect", "password", "newpassword123"));
        mvc.perform(post("/user/password/change").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(badChange)).andExpect(status().isUnauthorized());
        String change = json.writeValueAsString(Map.of("oldPassword", "password123", "password", "newpassword123"));
        mvc.perform(post("/user/password/update").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(change)).andExpect(status().isOk());
        mvc.perform(post("/user/password/update").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(change)).andExpect(status().isUnauthorized());
        mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(passwordLogin)).andExpect(status().isUnauthorized());
        String changedLogin = json.writeValueAsString(Map.of("phone", PHONE, "password", "newpassword123"));
        logged = mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(changedLogin)).andExpect(status().isOk()).andReturn();
        token = json.readTree(logged.getResponse().getContentAsString()).get("data").asText();
        code();
        String reset = json.writeValueAsString(Map.of("phone", PHONE, "code", "123456", "password", "resetpassword123"));
        mvc.perform(post("/user/password/reset").contentType(MediaType.APPLICATION_JSON).content(reset)).andExpect(status().isOk());
        mvc.perform(post("/user/password/reset").contentType(MediaType.APPLICATION_JSON).content(reset)).andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
        var passwordLimits = redis.keys("auth:test-rate-limit:password:*");
        if (passwordLimits != null && !passwordLimits.isEmpty()) redis.delete(passwordLimits);
        mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(changedLogin)).andExpect(status().isUnauthorized());
        mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("phone", PHONE, "password", "resetpassword123")))).andExpect(status().isOk());
    }

    @Test void passwordUpdateGeneratesFreshSaltForTheSamePassword() throws Exception {
        var encoder = new BCryptPasswordEncoder();
        String oldPassword = "password123";
        String newPassword = "newpassword123";
        jdbc.update("INSERT INTO t_user (xiaohongshu_id, nickname, phone, password) VALUES (?, ?, ?, ?)",
                "salt-test", "test", PHONE, encoder.encode(oldPassword));

        String firstHash = updatePasswordAndReadHash(oldPassword, newPassword);
        String secondHash = updatePasswordAndReadHash(newPassword, newPassword);

        assertThat(encoder.matches(newPassword, firstHash)).isTrue();
        assertThat(encoder.matches(newPassword, secondHash)).isTrue();
        assertThat(secondHash).isNotEqualTo(firstHash);
    }

    private String updatePasswordAndReadHash(String oldPassword, String newPassword) throws Exception {
        String login = json.writeValueAsString(Map.of("phone", PHONE, "password", oldPassword));
        var logged = mvc.perform(post("/user/doLogin").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk()).andReturn();
        String token = json.readTree(logged.getResponse().getContentAsString()).path("data").asText();
        String update = json.writeValueAsString(Map.of("oldPassword", oldPassword, "newPassword", newPassword));
        mvc.perform(post("/user/password/update").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(update)).andExpect(status().isOk());
        return jdbc.queryForObject("SELECT password FROM t_user WHERE phone = ?", String.class, PHONE);
    }

    @Test void verificationLoginDoesNotRegisterDeletedAccountOrOnBadCode() throws Exception {
        String login = json.writeValueAsString(Map.of("phone", PHONE, "code", "123456", "type", 1));
        code();
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("phone", PHONE, "code", "000000", "type", 1))))
            .andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user", Integer.class)).isZero();
        jdbc.update("INSERT INTO t_user (xiaohongshu_id, nickname, phone, is_deleted) VALUES (?, ?, ?, 1)", "deleted-id", "deleted", PHONE);
        code();
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(login)).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user", Integer.class)).isEqualTo(1);
    }

    @Test void verificationRegistrationRollsBackWhenRoleIsMissing() throws Exception {
        jdbc.execute("DELETE FROM t_role");
        code();
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("phone", PHONE, "code", "123456", "type", 1))))
            .andExpect(status().isServiceUnavailable());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user", Integer.class)).isZero();
        assertThat(idGenerator().nextId()).matches("[1-9][0-9]{0,18}");
    }

    @Test void permissionAnnotationsEnforceRolesAndRevocation() throws Exception {
        code();
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("123456"))).andExpect(status().isOk());
        String response = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("phone", PHONE, "password", "password123", "type", 2))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = json.readTree(response).path("data").asText();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test/permission/note")).andExpect(status().isUnauthorized());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test/permission/note").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test/permission/admin").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        jdbc.execute("DELETE FROM t_role_permission_rel WHERE permission_id = 1");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test/permission/note").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        jdbc.execute("UPDATE t_user SET status = 1");
        Long id = jdbc.queryForObject("SELECT id FROM t_user WHERE phone = ?", Long.class, PHONE);
        assertThat(stp.getPermissionList(id, "login")).isEmpty();
    }

    @Test void existingSessionAfterAccountDisabledOrDeleted() throws Exception {
        String hash = new BCryptPasswordEncoder().encode("password123");
        jdbc.update("INSERT INTO t_user (xiaohongshu_id, nickname, phone, password) VALUES (?, ?, ?, ?)", "session-test", "test", PHONE, hash);
        Long userId = jdbc.queryForObject("SELECT id FROM t_user WHERE phone = ?", Long.class, PHONE);
        jdbc.update("INSERT INTO t_user_role_rel (user_id, role_id) SELECT ?, id FROM t_role WHERE role_key = 'normal_user'", userId);
        for (String field : java.util.List.of("status", "is_deleted")) {
            jdbc.execute("UPDATE t_user SET status = 0, is_deleted = 0");
            String response = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                    .content(json.writeValueAsString(Map.of("phone", PHONE, "password", "password123", "type", 2))))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String token = json.readTree(response).path("data").asText();
            try {
                mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test/permission/note").header("Authorization", "Bearer " + token))
                        .andExpect(status().isOk());
                jdbc.execute("UPDATE t_user SET " + field + " = 1");
                mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/user/isLogin").header("Authorization", "Bearer " + token))
                        .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(true));
                mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test").header("Authorization", "Bearer " + token))
                        .andExpect(status().isOk());
                mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test/permission/note").header("Authorization", "Bearer " + token))
                        .andExpect(status().isForbidden());
            } finally {
                cn.dev33.satoken.stp.StpUtil.logoutByTokenValue(token);
            }
        }
    }

    @Test void missingDefaultRoleRollsBackRegistration() throws Exception {
        jdbc.execute("DELETE FROM t_role");
        code();
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("123456"))).andExpect(status().isServiceUnavailable());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user", Integer.class)).isZero();
    }

    @Test void databaseFailureAfterUserInsertRollsBackAndAllowsRetryWithNewCode() throws Exception {
        // The role assignment query fails after the user insert, inside the same transaction.
        jdbc.execute("DROP TABLE t_role");
        code();
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("123456")))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.errorCode").value("AUTH-20008"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user WHERE phone = ?", Integer.class, PHONE)).isZero();
        assertThat(redis.hasKey(KEY)).isFalse();
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("123456")))
            .andExpect(status().isBadRequest());

        jdbc.execute("CREATE TABLE t_role (id BIGINT PRIMARY KEY, role_key VARCHAR(32) UNIQUE, status TINYINT NOT NULL DEFAULT 0, is_deleted BIT NOT NULL DEFAULT 0)");
        jdbc.execute("INSERT INTO t_role (id, role_key) VALUES (1, 'admin'), (42, 'normal_user')");
        redis.opsForValue().set(KEY, "654321", Duration.ofMinutes(3));
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("654321")))
            .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user WHERE phone = ?", Integer.class, PHONE)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM t_user_role_rel", Integer.class)).isEqualTo(1);
        mvc.perform(post("/user/register").contentType(MediaType.APPLICATION_JSON).content(body("654321")))
            .andExpect(status().isBadRequest());
    }

    @Test void directAccessRequiresLoginAndDiagnosticsPermission() throws Exception {
        jdbc.execute("INSERT INTO t_user (id, xiaohongshu_id, nickname, phone) VALUES (101, '101', 'user', '13800000101'), (102, '102', 'admin', '13800000102')");
        jdbc.execute("INSERT INTO t_user_role_rel (user_id, role_id) VALUES (101, 42), (102, 1)");
        String userToken = cn.dev33.satoken.stp.StpUtil.createLoginSession("101");
        String adminToken = cn.dev33.satoken.stp.StpUtil.createLoginSession("102");
        com.xiaohongshu.common.SessionVersionGuard.record(userToken, 0);
        com.xiaohongshu.common.SessionVersionGuard.record(adminToken, 0);
        try {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test")).andExpect(status().isUnauthorized());
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/test").header("Authorization", "Bearer " + userToken)).andExpect(status().isOk());
            mvc.perform(post("/test2").header("Authorization", "Bearer " + userToken).contentType(MediaType.APPLICATION_JSON).content("{\"nickName\":\"ok\"}")).andExpect(status().isForbidden());
            mvc.perform(post("/test2").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content("{\"nickName\":\"ok\"}")).andExpect(status().isOk());
            jdbc.execute("DELETE FROM t_role_permission_rel WHERE role_id = 1 AND permission_id = 3");
            mvc.perform(post("/test2").header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content("{\"nickName\":\"ok\"}")).andExpect(status().isForbidden());
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/user/isLogin")).andExpect(status().isOk());
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/login")).andExpect(status().isMethodNotAllowed());
        } finally {
            cn.dev33.satoken.stp.StpUtil.logoutByTokenValue(userToken);
            cn.dev33.satoken.stp.StpUtil.logoutByTokenValue(adminToken);
        }
    }
}

