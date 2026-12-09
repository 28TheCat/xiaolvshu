package com.xiaohongshu.gateway;

import cn.dev33.satoken.stp.StpUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.converter.ByteArrayHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.web.client.ResponseErrorHandler;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;
import java.io.IOException;
import org.springframework.util.LinkedMultiValueMap;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.cloud.nacos.discovery.enabled=false",
    "spring.cloud.nacos.config.enabled=false", "spring.cloud.nacos.config.import-check.enabled=false",
    "spring.datasource.url=jdbc:h2:mem:gateway_test", "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.config.import="
})
class GatewayIntegrationTest {
    static final HttpServer upstream = createServer();
    static final HttpServer storage = createStorageServer();
    static final HttpServer userUpstream = createServer();
    @LocalServerPort int port;
    RestTemplate client = new RestTemplate(new JdkClientHttpRequestFactory());
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    @BeforeEach void configureClient() {
        client.setUriTemplateHandler(new DefaultUriBuilderFactory("http://127.0.0.1:" + port));
        client.setErrorHandler(new ResponseErrorHandler() {
            @Override
            public boolean hasError(ClientHttpResponse response) {
                return false;
            }

            @Override
            public void handleError(ClientHttpResponse response) throws IOException {
            }
        });
        var jackson = new MappingJackson2HttpMessageConverter();
        client.getMessageConverters().add(0, new ByteArrayHttpMessageConverter());
        client.getMessageConverters().add(0, new StringHttpMessageConverter());
        client.getMessageConverters().add(2, jackson);
    }

    static HttpServer createServer() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                exchange.getResponseHeaders().set("X-Test-Upstream-Port", Integer.toString(server.getAddress().getPort()));
                if ("mode=disconnect".equals(exchange.getRequestURI().getQuery())) {
                    exchange.close();
                    return;
                }
                if (exchange.getRequestHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                    exchange.getResponseHeaders().add("X-Test-Authorization-Forwarded", "true");
                }
                var userIds = exchange.getRequestHeaders().get("userId");
                if (userIds != null) {
                    exchange.getResponseHeaders().put("X-Test-Forwarded-User-Id", userIds);
                }
                if ("/user/update".equals(exchange.getRequestURI().getPath())) {
                    String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("X-Test-Multipart-Forwarded",
                            Boolean.toString(body.contains("name=\"nickname\"") && body.contains("new-nickname")));
                }
                if ("mode=deny".equals(exchange.getRequestURI().getQuery())) {
                    byte[] bytes = "{\"errorCode\":\"UPSTREAM_DENIED\"}".getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
                    exchange.sendResponseHeaders(403, bytes.length);
                    try (var body = exchange.getResponseBody()) { body.write(bytes); }
                    return;
                }
                byte[] bytes = (exchange.getRequestMethod() + " " + exchange.getRequestURI().getPath()).getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, bytes.length);
                try (var body = exchange.getResponseBody()) { body.write(bytes); }
            });
            server.start();
            return server;
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }
    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("AUTH_SERVER", () -> "http://127.0.0.1:" + upstream.getAddress().getPort());
        registry.add("STORAGE_SERVER", () -> "http://127.0.0.1:" + storage.getAddress().getPort());
        registry.add("USER_SERVER", () -> "http://127.0.0.1:" + userUpstream.getAddress().getPort());
    }
    @AfterAll static void stop() {
        upstream.stop(0);
        storage.stop(0);
        userUpstream.stop(0);
    }

    static HttpServer createStorageServer() {
        try {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/upload/single", exchange -> {
                try (exchange) {
                    var headers = exchange.getResponseHeaders();
                    String userId = exchange.getRequestHeaders().getFirst("userId");
                    if (userId != null) {
                        headers.set("X-Test-Forwarded-User-Id", userId);
                    }
                    headers.set("X-Test-Upload-Type", exchange.getRequestHeaders().getFirst(HttpHeaders.CONTENT_TYPE));
                    byte[] bytes = exchange.getRequestBody().readAllBytes();
                    exchange.sendResponseHeaders(200, bytes.length);
                    exchange.getResponseBody().write(bytes);
                }
            });
            server.createContext("/media/", exchange -> {
                try (exchange) {
                    if (!"bytes=2-4".equals(exchange.getRequestHeaders().getFirst(HttpHeaders.RANGE))) {
                        exchange.sendResponseHeaders(400, -1);
                        return;
                    }
                    exchange.getResponseHeaders().set(HttpHeaders.CONTENT_RANGE, "bytes 2-4/10");
                    exchange.sendResponseHeaders(206, 3);
                    exchange.getResponseBody().write(new byte[]{2, 3, 4});
                }
            });
            server.start();
            return server;
        } catch (Exception ex) { throw new IllegalStateException(ex); }
    }

    @Test void mediaReadsArePublicAndForwardRangeHeaders() {
        String path = "/api/media/ceef81ae-a07a-4096-a01d-93717bf2df6d";
        var headers = new HttpHeaders();
        headers.set(HttpHeaders.RANGE, "bytes=2-4");
        var media = client.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), byte[].class);
        assertThat(media.getStatusCode()).isEqualTo(HttpStatus.PARTIAL_CONTENT);
        assertThat(media.getHeaders().getFirst(HttpHeaders.CONTENT_RANGE)).isEqualTo("bytes 2-4/10");
        assertThat(media.getBody()).containsExactly(2, 3, 4);
        assertError(client.postForEntity(path, "{}", JsonNode.class), HttpStatus.UNAUTHORIZED,
                "COMMON_401", "请先登录后再访问");
    }

    @Test void publicRoutesAreMethodSpecificAndForwarded() {
        var headers = new HttpHeaders();
        headers.add("userid", "9999");
        var result = client.postForEntity("/api/login", new HttpEntity<>("{}", headers), String.class);
        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo("POST /login");
        assertThat(result.getHeaders()).doesNotContainKey("X-Test-Forwarded-User-Id");
        for (String path : new String[]{"/user/register", "/user/doLogin", "/verification/code/send", "/user/password/reset"}) {
            var forwarded = client.postForEntity("/api" + path, "{}", String.class);
            assertThat(forwarded.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(forwarded.getBody()).isEqualTo("POST " + path);
        }
        for (String path : new String[]{"/user/doLogin", "/user/isLogin"}) {
            var forwarded = client.getForEntity("/api" + path, String.class);
            assertThat(forwarded.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(forwarded.getBody()).isEqualTo("GET " + path);
        }
        assertError(client.getForEntity("/api/login", JsonNode.class), HttpStatus.UNAUTHORIZED,
                "COMMON_401", "请先登录后再访问");
        assertError(client.postForEntity("/api/login/extra", "{}", JsonNode.class), HttpStatus.UNAUTHORIZED,
                "COMMON_401", "请先登录后再访问");
    }

    @Test void tokenIsCheckedAgainstRedisAndRevocationTakesEffect() {
        var headers = new HttpHeaders();
        headers.add("userid", "9999");
        headers.add("USERID", "8888");
        assertError(client.exchange("/api/test", HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class),
                HttpStatus.UNAUTHORIZED, "COMMON_401", "请先登录后再访问");
        assertError(client.postForEntity("/api/user/logout", new HttpEntity<>(headers), JsonNode.class),
                HttpStatus.UNAUTHORIZED, "COMMON_401", "请先登录后再访问");
        headers.setBearerAuth("invalid-token");
        assertError(client.exchange("/api/test", HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class),
                HttpStatus.UNAUTHORIZED, "COMMON_401", "登录凭证无效或已失效，请重新登录");
        jdbc.execute("CREATE TABLE t_user (id BIGINT PRIMARY KEY, session_version BIGINT NOT NULL)");
        jdbc.update("INSERT INTO t_user VALUES (4242, 0)");
        String token = StpUtil.createLoginSession(4242L);
        com.xiaohongshu.common.SessionVersionGuard.record(token, 0);
        try {
            headers.remove(HttpHeaders.AUTHORIZATION);
            headers.set("satoken", token);
            assertError(client.exchange("/api/test", HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class),
                    HttpStatus.UNAUTHORIZED, "COMMON_401", "请先登录后再访问");
            headers.remove("satoken");
            headers.setBearerAuth(token);
            var accepted = client.exchange("/api/test", HttpMethod.GET, new HttpEntity<>(headers), String.class);
            assertThat(accepted.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(accepted.getBody()).isEqualTo("GET /test");
            assertThat(accepted.getHeaders().get("X-Test-Forwarded-User-Id")).containsExactly("4242");
            headers.remove("userId");
            headers.set(HttpHeaders.AUTHORIZATION, "Bearer");
            assertError(client.exchange("/api/test", HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class),
                    HttpStatus.UNAUTHORIZED, "COMMON_401", "登录凭证格式错误，请使用 Bearer Token");
            headers.remove("satoken");
            assertError(client.getForEntity("/api/test?satoken=" + token, JsonNode.class),
                    HttpStatus.UNAUTHORIZED, "COMMON_401", "请先登录后再访问");
            headers.setBearerAuth(token);
            assertMultipartForwarded(token);
            accepted = client.exchange("/api/test", HttpMethod.GET, new HttpEntity<>(headers), String.class);
            assertThat(accepted.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(accepted.getHeaders().getFirst("X-Test-Authorization-Forwarded")).isEqualTo("true");
            assertThat(accepted.getHeaders().get("X-Test-Forwarded-User-Id")).containsExactly("4242");
            var logout = client.postForEntity("/api/user/logout", new HttpEntity<>(headers), String.class);
            assertThat(logout.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(logout.getBody()).isEqualTo("POST /user/logout");
            assertThat(logout.getHeaders().getFirst("X-Test-Authorization-Forwarded")).isEqualTo("true");
            for (String path : new String[]{"/user/me", "/user/profile", "/user/profile/10000"}) {
                var profile = client.exchange("/api" + path, HttpMethod.GET, new HttpEntity<>(headers), String.class);
                assertThat(profile.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(profile.getBody()).isEqualTo("GET " + path);
                assertThat(profile.getHeaders().getFirst("X-Test-Upstream-Port"))
                        .isEqualTo(Integer.toString(userUpstream.getAddress().getPort()));
            }
            assertThat(logout.getHeaders().getFirst("X-Test-Upstream-Port"))
                    .isEqualTo(Integer.toString(upstream.getAddress().getPort()));
            for (String path : new String[]{"/user/password/update", "/user/password/change", "/user/password/set"}) {
                var password = client.postForEntity("/api" + path, new HttpEntity<>("{}", headers), String.class);
                assertThat(password.getStatusCode()).isEqualTo(HttpStatus.OK);
                assertThat(password.getBody()).isEqualTo("POST " + path);
                assertThat(password.getHeaders().getFirst("X-Test-Upstream-Port"))
                        .isEqualTo(Integer.toString(upstream.getAddress().getPort()));
            }
            var multipartHeaders = new HttpHeaders();
            multipartHeaders.setBearerAuth(token);
            multipartHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);
            var form = new org.springframework.util.LinkedMultiValueMap<String, Object>();
            form.add("nickname", "new-nickname");
            var update = client.postForEntity("/api/user/update", new HttpEntity<>(form, multipartHeaders), String.class);
            assertThat(update.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(update.getBody()).isEqualTo("POST /user/update");
            assertThat(update.getHeaders().getFirst("X-Test-Upstream-Port"))
                    .isEqualTo(Integer.toString(userUpstream.getAddress().getPort()));
            assertThat(update.getHeaders().getFirst("X-Test-Multipart-Forwarded")).isEqualTo("true");
            var denied = getWithHeaders("/api/test?mode=deny", headers);
            assertThat(denied.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(denied.getBody().path("errorCode").asText()).isEqualTo("UPSTREAM_DENIED");
            jdbc.update("UPDATE t_user SET session_version = 1 WHERE id = 4242");
            assertError(getWithHeaders("/api/test", headers), HttpStatus.UNAUTHORIZED, "COMMON_401", "当前会话已失效，请重新登录");
            jdbc.execute("DROP TABLE t_user");
            assertError(getWithHeaders("/api/test", headers), HttpStatus.SERVICE_UNAVAILABLE, "COMMON_500", "登录校验服务暂不可用，请稍后重试");
            StpUtil.logoutByTokenValue(token);
            assertError(client.exchange("/api/test", HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class),
                    HttpStatus.UNAUTHORIZED, "COMMON_401", "登录凭证无效或已失效，请重新登录");
            assertError(client.postForEntity("/api/user/logout", new HttpEntity<>(headers), JsonNode.class),
                    HttpStatus.UNAUTHORIZED, "COMMON_401", "登录凭证无效或已失效，请重新登录");
        } finally { StpUtil.logoutByTokenValue(token); }
    }

    @Test void routeAndProxyFailuresUseTheSharedResponse() {
        assertError(client.getForEntity("/missing", JsonNode.class),
                HttpStatus.NOT_FOUND, "COMMON_404", "请求的资源不存在");
        assertError(client.getForEntity("/api/user/isLogin?mode=disconnect", JsonNode.class),
                HttpStatus.BAD_GATEWAY, "GATEWAY_502", "下游服务暂不可用，请稍后重试");
    }

    private ResponseEntity<JsonNode> getWithHeaders(String path, HttpHeaders headers) {
        return client.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), JsonNode.class);
    }

    private void assertMultipartForwarded(String token) {
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("file", new ByteArrayResource("upload-content".getBytes(StandardCharsets.UTF_8)) {
            @Override public String getFilename() { return "example.png"; }
        });
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        assertError(client.postForEntity("/api/upload/single", new HttpEntity<>(parts, headers), JsonNode.class),
                HttpStatus.UNAUTHORIZED, "COMMON_401", "请先登录后再访问");
        headers.setBearerAuth(token);
        var uploaded = client.postForEntity("/api/upload/single", new HttpEntity<>(parts, headers), String.class);
        assertThat(uploaded.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(uploaded.getHeaders().getFirst("X-Test-Forwarded-User-Id")).isEqualTo("4242");
        assertThat(uploaded.getHeaders().getFirst("X-Test-Upload-Type")).contains("multipart/form-data", "boundary=");
        assertThat(uploaded.getBody()).contains("name=\"file\"", "filename=\"example.png\"", "upload-content");
    }

    private void assertAnonymousForwarded(ResponseEntity<String> result, String upstreamRequest) {
        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(upstreamRequest);
        assertThat(result.getHeaders()).doesNotContainKey("X-Test-Forwarded-User-Id");
    }

    private void assertError(ResponseEntity<JsonNode> result, HttpStatus status, String code, String message) {
        assertThat(result.getStatusCode()).isEqualTo(status);
        assertThat(result.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
        assertThat(result.getBody().path("success").asBoolean(true)).isFalse();
        assertThat(result.getBody().path("errorCode").asText()).isEqualTo(code);
        assertThat(result.getBody().path("message").asText()).isEqualTo(message);
        assertThat(result.getBody().path("data").isNull()).isTrue();
    }
}

