package com.alibaba.cloud.nacos.configdata;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.NacosConfigProperties;
import com.alibaba.cloud.nacos.client.NacosPropertySource;
import com.alibaba.nacos.api.config.ConfigService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.BootstrapRegistry;
import org.springframework.boot.DefaultBootstrapContext;
import org.springframework.boot.context.config.ConfigDataLoaderContext;
import org.springframework.boot.context.config.Profiles;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.logging.DeferredLogs;
import org.springframework.mock.env.MockEnvironment;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Nacos 配置数据加载器刷新兼容性测试类，验证导入的配置能够封装为支持动态刷新的 {@link NacosPropertySource}。
 */
class NacosLoaderRefreshCompatibilityTest {
    /**
     * 验证导入的 Nacos YAML 配置会被加载为可刷新的 {@link NacosPropertySource} 并正确解析属性键值。
     *
     * @throws Exception 配置加载过程中可能抛出的异常
     */
    @Test
    void importedConfigUsesRefreshableNacosPropertySource() throws Exception {
        // 模拟 Nacos ConfigService 返回测试用 YAML 配置，并装配引导上下文所需 Bean
        var service = mock(ConfigService.class);
        when(service.getConfig("xiaohongshu-auth", "DEFAULT_GROUP", 3000)).thenReturn("auth:\n  rate-limit:\n    prefix: example");
        var manager = mock(NacosConfigManager.class);
        when(manager.getConfigService()).thenReturn(service);
        var properties = new NacosConfigProperties();
        properties.setTimeout(3000);
        var bootstrap = new DefaultBootstrapContext();
        bootstrap.register(Binder.class, BootstrapRegistry.InstanceSupplier.of(Binder.get(new MockEnvironment())));
        bootstrap.register(NacosConfigManager.class, BootstrapRegistry.InstanceSupplier.of(manager));
        bootstrap.register(NacosConfigProperties.class, BootstrapRegistry.InstanceSupplier.of(properties));
        ConfigDataLoaderContext context = () -> bootstrap;
        // 构造开启 refresh=true 的 Nacos 配置资源并调用 NacosConfigDataLoader 加载
        var resource = new NacosConfigDataResource(properties, false, mock(Profiles.class),
            new DeferredLogs().getLog(getClass()),
            new NacosConfigDataResource.NacosItemConfig("DEFAULT_GROUP", "xiaohongshu-auth", "yaml", true, "remote"));
        var loaded = new NacosConfigDataLoader(new DeferredLogs()).load(context, resource);
        // 断言仅生成一个配置源，类型为可刷新的 NacosPropertySource 且属性值匹配预期
        assertEquals(1, loaded.getPropertySources().size());
        var source = assertInstanceOf(NacosPropertySource.class, loaded.getPropertySources().get(0));
        assertEquals("example", source.getProperty("auth.rate-limit.prefix"));
    }
}
