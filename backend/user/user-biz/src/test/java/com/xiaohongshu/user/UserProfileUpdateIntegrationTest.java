package com.xiaohongshu.user;

import cn.dev33.satoken.stp.StpUtil;
import com.sun.net.httpserver.HttpServer;
import com.xiaohongshu.common.SessionVersionGuard;
import com.xiaohongshu.common.constant.GlobalConstants;
import com.xiaohongshu.storage.api.FileFeignApi;
import com.xiaohongshu.user.service.RolePermissionSyncService;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false", "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:profile_update;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password="
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@MockitoBean(types = RolePermissionSyncService.class)
class UserProfileUpdateIntegrationTest {
    private static final String MEDIA_PREFIX = "/api/media/00000000-0000-0000-0000-00000000000";
    private static final AtomicInteger UPLOADS = new AtomicInteger();
    private static final AtomicReference<List<String>> FILE_TEST_USER_IDS = new AtomicReference<>();
    private static final ConcurrentLinkedQueue<List<String>> UPLOAD_USER_IDS = new ConcurrentLinkedQueue<>();
    private static final HttpServer STORAGE = startStorage();
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired FileFeignApi files;
    private String token;

    @DynamicPropertySource
    static void storageDiscovery(DynamicPropertyRegistry registry) {
        registry.add("user.storage-url", () -> "");
        registry.add("spring.cloud.discovery.client.simple.instances.object-storage[0].uri",
                () -> "http://127.0.0.1:" + STORAGE.getAddress().getPort());
    }

    @BeforeEach
    void prepareUsers() {
        UPLOADS.set(0);
        FILE_TEST_USER_IDS.set(null);
        UPLOAD_USER_IDS.clear();
        jdbc.execute("DROP TABLE IF EXISTS t_user");
        jdbc.execute("""
                CREATE TABLE t_user (id BIGINT PRIMARY KEY, xiaohongshu_id VARCHAR(15), nickname VARCHAR(24),
                    avatar VARCHAR(120), background_img VARCHAR(120), introduction VARCHAR(100), sex TINYINT DEFAULT 0,
                    birthday DATE, status TINYINT DEFAULT 0, is_deleted BIT DEFAULT 0, session_version BIGINT DEFAULT 0,
                    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP)
                """);
        jdbc.update("INSERT INTO t_user (id, xiaohongshu_id, nickname) VALUES (1, '10001', 'original'), (2, '10002', 'other')");
        token = StpUtil.createLoginSession(1L);
        SessionVersionGuard.record(token, 0);
    }

    @AfterEach
    void logout() {
        StpUtil.logoutByTokenValue(token);
    }

    @AfterAll
    static void stopStorage() {
        STORAGE.stop(0);
    }

    @Test
    void forwardsTheSignedInUsersFileTestThroughFeign() throws Exception {
        mvc.perform(post("/user/file/test").header(GlobalConstants.USER_ID_HEADER, "2"))
                .andExpect(status().isUnauthorized());
        assertThat(FILE_TEST_USER_IDS.get()).isNull();

        mvc.perform(post("/user/file/test").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .header(GlobalConstants.USER_ID_HEADER, "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("object-storage"));
        assertThat(FILE_TEST_USER_IDS.get()).containsExactly("1");

        assertThat(files.test().isSuccess()).isTrue();
        assertThat(FILE_TEST_USER_IDS.get()).isEmpty();
    }

    @Test
    void updatesOnlyTheSignedInUserAndPersistsBothImageUrls() throws Exception {
        mvc.perform(multipart("/user/update")
                        .file(image("avatar", "avatar.png")).file(image("backgroundImg", "background.png"))
                        .param("id", "2").param("nickname", " updated ").param("sex", "2")
                        .param("birthday", "2001-02-03").param("introduction", "hello")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));

        assertThat(UPLOAD_USER_IDS).containsExactly(List.of("1"), List.of("1"));
        var saved = jdbc.queryForMap("SELECT * FROM t_user WHERE id = 1");
        assertThat(saved).containsEntry("NICKNAME", "updated").containsEntry("INTRODUCTION", "hello")
                .containsEntry("AVATAR", MEDIA_PREFIX + "1").containsEntry("BACKGROUND_IMG", MEDIA_PREFIX + "2");
        assertThat(((Number) saved.get("SEX")).intValue()).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT birthday FROM t_user WHERE id = 1", LocalDate.class))
                .isEqualTo(LocalDate.of(2001, 2, 3));
        assertThat(jdbc.queryForObject("SELECT nickname FROM t_user WHERE id = 2", String.class)).isEqualTo("other");

        mvc.perform(multipart("/user/update").param("introduction", "")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT introduction FROM t_user WHERE id = 1", String.class)).isNull();
        assertThat(jdbc.queryForObject("SELECT avatar FROM t_user WHERE id = 1", String.class)).isEqualTo(MEDIA_PREFIX + "1");
    }

    @Test
    void rejectsUnauthorizedOrInvalidRequestsAndKeepsProfileOnUploadFailure() throws Exception {
        mvc.perform(multipart("/user/update").param("nickname", "changed"))
                .andExpect(status().isUnauthorized());
        mvc.perform(multipart("/user/update").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/user/update").param("birthday", "2099-01-01")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/user/update").file(image("avatar", "avatar.png"))
                        .file(image("backgroundImg", "rejected.png")).param("nickname", "changed")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnsupportedMediaType());
        assertThat(jdbc.queryForObject("SELECT nickname FROM t_user WHERE id = 1", String.class)).isEqualTo("original");
        assertThat(jdbc.queryForObject("SELECT avatar FROM t_user WHERE id = 1", String.class)).isNull();
    }

    @Test
    void returnsTheFailedImageCodeWithoutUpdatingTheProfile() throws Exception {
        mvc.perform(multipart("/user/update").file(image("avatar", "unavailable.png"))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("USER-20005"));

        mvc.perform(multipart("/user/update").file(image("avatar", "avatar.png"))
                        .file(image("backgroundImg", "unavailable.png")).param("nickname", "changed")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errorCode").value("USER-20006"));

        assertThat(jdbc.queryForMap("SELECT nickname, avatar, background_img FROM t_user WHERE id = 1"))
                .containsEntry("NICKNAME", "original").containsEntry("AVATAR", null)
                .containsEntry("BACKGROUND_IMG", null);
    }

    private static MockMultipartFile image(String field, String name) {
        return new MockMultipartFile(field, name, "image/png", new byte[] {1, 2, 3});
    }

    private static HttpServer startStorage() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/file/test", exchange -> {
                try (exchange) {
                    if (!"POST".equals(exchange.getRequestMethod()) || !"/file/test".equals(exchange.getRequestURI().getPath())) {
                        exchange.sendResponseHeaders(405, -1);
                        return;
                    }
                    FILE_TEST_USER_IDS.set(exchange.getRequestHeaders()
                            .getOrDefault(GlobalConstants.USER_ID_HEADER, List.of()));
                    byte[] result = "{\"success\":true,\"data\":\"object-storage\"}".getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json");
                    exchange.sendResponseHeaders(200, result.length);
                    exchange.getResponseBody().write(result);
                }
            });
            server.createContext("/file/upload", exchange -> {
                try (exchange) {
                    UPLOAD_USER_IDS.add(exchange.getRequestHeaders()
                            .getOrDefault(GlobalConstants.USER_ID_HEADER, List.of()));
                    String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    if (!body.contains("name=\"file\"") || body.contains("rejected.png")) {
                        exchange.sendResponseHeaders(415, -1);
                        return;
                    }
                    if (body.contains("unavailable.png")) {
                        exchange.sendResponseHeaders(503, -1);
                        return;
                    }
                    String url = MEDIA_PREFIX + UPLOADS.incrementAndGet();
                    byte[] result = ("{\"success\":true,\"data\":{\"key\":\"media/example\",\"url\":\"" + url + "\"}}")
                            .getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, "application/json");
                    exchange.sendResponseHeaders(200, result.length);
                    exchange.getResponseBody().write(result);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
