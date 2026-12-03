package com.xiaohongshu.auth;

import com.alibaba.druid.spring.boot.autoconfigure.DruidDataSourceWrapper;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.context.properties.ConfigurationPropertiesBeans;
import org.springframework.cloud.context.properties.ConfigurationPropertiesRebinder;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.MapPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class DruidDataSourceRefreshTest {

    @Test
    void configurationRefreshLeavesDruidPoolOpen() throws Exception {
        var pool = new DruidDataSourceWrapper();
        pool.setUrl("jdbc:h2:mem:druid_refresh_test;DB_CLOSE_DELAY=-1");
        pool.setUsername("sa");
        pool.setPassword("");
        pool.init();

        try (var context = new GenericApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                    "test-refresh-exclusions",
                    Map.of("spring.cloud.refresh.never-refreshable",
                            "dataSource,com.alibaba.druid.pool.DruidDataSource,"
                                    + "com.alibaba.druid.spring.boot.autoconfigure.DruidDataSourceWrapper")));
            context.getBeanFactory().registerSingleton("druidPool", pool);
            context.refresh();

            var propertiesBeans = new ConfigurationPropertiesBeans() {
                @Override
                public Set<String> getBeanNames() {
                    return Set.of("druidPool");
                }
            };
            var rebinder = new ConfigurationPropertiesRebinder(propertiesBeans);
            rebinder.setApplicationContext(context);

            rebinder.onApplicationEvent(new EnvironmentChangeEvent(this, Set.of("spring.datasource.url")));
            assertFalse(rebinder.getErrors().containsKey("druidPool"));
            try (Connection connection = pool.getConnection();
                 Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT 1")) {
                result.next();
                assertEquals(1, result.getInt(1));
            }
        } finally {
            pool.close();
        }
    }
}
