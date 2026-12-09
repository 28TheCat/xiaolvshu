package com.xiaohongshu.user;

import com.xiaohongshu.user.api.client.UserLoginClient;
import com.xiaohongshu.user.api.UserLoginInfo;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.openfeign.FeignClientBuilder;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.nacos.discovery.enabled=false", "spring.cloud.nacos.config.enabled=false",
        "spring.config.import=", "spring.datasource.url=jdbc:h2:mem:login_lookup;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=", "user.login-lookup-token=test-token",
        "user.role-permission-sync.enabled=false"
})
@ActiveProfiles("test")
class UserLoginLookupIntegrationTest {
    private static final String TOKEN = "test-token";
    @Autowired ApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @LocalServerPort int port;
    private UserLoginClient client;

    @BeforeEach
    void setUp() {
        jdbc.execute("DROP TABLE IF EXISTS t_user");
        jdbc.execute("""
                CREATE TABLE t_user (id BIGINT PRIMARY KEY, phone VARCHAR(11), password VARCHAR(64),
                    status TINYINT, is_deleted BIT, session_version BIGINT DEFAULT 7 NOT NULL)
                """);
        jdbc.update("""
                INSERT INTO t_user (id, phone, password, status, is_deleted) VALUES
                    (1, '13800000001', 'stored-hash', 0, 0), (2, '13800000002', NULL, 0, 0),
                    (3, '13800000003', 'disabled-hash', 1, 0), (4, '13800000004', 'deleted-hash', 0, 1)
                """);
        client = new FeignClientBuilder(context).forType(UserLoginClient.class, "user")
                .url("http://127.0.0.1:" + port).build();
    }

    @Test
    void looksUpOnlyActiveUsersAndPreservesNullHashes() {
        var found = client.findByPhone(TOKEN, new UserLoginClient.PhoneLookup("13800000001"));
        assertThat(found.isSuccess()).isTrue();
        assertThat(found.getData()).isEqualTo(new UserLoginInfo(1, "13800000001", "stored-hash", 7));
        assertThat(client.findByPhone(TOKEN, new UserLoginClient.PhoneLookup("13800000002")).getData())
                .isEqualTo(new UserLoginInfo(2, "13800000002", null, 7));
        var active = new UserLoginClient.IdLookup(1);
        assertThat(client.findById(TOKEN, active).getData()).isEqualTo(found.getData());
        assertThat(client.findSessionVersion(TOKEN, new UserLoginClient.VersionLookup(1, false)).getData()).isEqualTo(7L);
        assertThat(client.findSessionVersion(TOKEN, new UserLoginClient.VersionLookup(3, false)).getData()).isNull();
        assertThat(client.findSessionVersion(TOKEN, new UserLoginClient.VersionLookup(3, true)).getData())
                .isEqualTo(7L);
        for (String phone : new String[] {"13800000003", "13800000004", "13800000005"}) {
            var absent = client.findByPhone(TOKEN, new UserLoginClient.PhoneLookup(phone));
            assertThat(absent.isSuccess()).isTrue();
            assertThat(absent.getData()).isNull();
        }
    }

    @Test
    void requiresTheServiceTokenAndValidatesPhoneNumbers() {
        var request = new UserLoginClient.PhoneLookup("13800000001");
        assertThatThrownBy(() -> client.findByPhone(null, request)).isInstanceOf(FeignException.Forbidden.class);
        assertThatThrownBy(() -> client.findByPhone("wrong-token", request)).isInstanceOf(FeignException.Forbidden.class);
        assertThatThrownBy(() -> client.findSessionVersion("wrong-token", new UserLoginClient.VersionLookup(1, false)))
                .isInstanceOf(FeignException.Forbidden.class);
        assertThatThrownBy(() -> client.findByPhone(TOKEN, new UserLoginClient.PhoneLookup("invalid")))
                .isInstanceOf(FeignException.BadRequest.class);
    }
}
