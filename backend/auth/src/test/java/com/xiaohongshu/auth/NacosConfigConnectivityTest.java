package com.xiaohongshu.auth;

import com.alibaba.nacos.api.PropertyKeyConst;
import com.alibaba.nacos.api.NacosFactory;
import com.alibaba.nacos.api.config.ConfigService;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.junit.jupiter.EnabledIf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIf(
        expression = "#{systemEnvironment['NACOS_INTEGRATION_TEST'] == 'true'}",
        reason = "Set NACOS_INTEGRATION_TEST=true to run against a live Nacos server")
class NacosConfigConnectivityTest {

    @Test
    void publishesAndReadsTemporaryConfig() throws Exception {
        Properties properties = new Properties();
        properties.setProperty(PropertyKeyConst.SERVER_ADDR,
                environmentValue("NACOS_SERVER_ADDR", "127.0.0.1:8848"));
        setPropertyIfPresent(properties, PropertyKeyConst.NAMESPACE, "NACOS_NAMESPACE");
        setPropertyIfPresent(properties, PropertyKeyConst.USERNAME, "NACOS_USERNAME");
        setPropertyIfPresent(properties, PropertyKeyConst.PASSWORD, "NACOS_PASSWORD");
        setPropertyIfPresent(properties, PropertyKeyConst.ACCESS_KEY, "NACOS_ACCESS_KEY");
        setPropertyIfPresent(properties, PropertyKeyConst.SECRET_KEY, "NACOS_SECRET_KEY");

        String group = environmentValue("NACOS_GROUP", "DEFAULT_GROUP");
        String dataId = "nacos-connectivity-test-" + UUID.randomUUID();
        String content = "probe: " + UUID.randomUUID();
        ConfigService configService = NacosFactory.createConfigService(properties);
        boolean published = false;
        try {
            published = configService.publishConfig(dataId, group, content, "text");
            assertTrue(published, "Nacos should accept the temporary test config");
            assertEquals(content, configService.getConfig(dataId, group, 5000));
        } finally {
            try {
                if (published) {
                    configService.removeConfig(dataId, group);
                }
            } finally {
                configService.shutDown();
            }
        }
    }

    private static String environmentValue(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static void setPropertyIfPresent(Properties properties, String property, String environmentVariable) {
        String value = System.getenv(environmentVariable);
        if (value != null && !value.isBlank()) {
            properties.setProperty(property, value);
        }
    }
}
