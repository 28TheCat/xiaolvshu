/*
 * Copyright 2013-2023 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.alibaba.cloud.nacos.configdata;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.cloud.nacos.NacosConfigProperties;
import com.alibaba.cloud.nacos.NacosPropertiesPrefixer;
import com.alibaba.cloud.nacos.NacosPropertySourceRepository;
import com.alibaba.cloud.nacos.client.NacosPropertySource;
import com.alibaba.cloud.nacos.parser.NacosDataParserHandler;
import com.alibaba.nacos.api.config.ConfigService;
import com.alibaba.nacos.api.exception.NacosException;
import org.apache.commons.logging.Log;

import org.springframework.boot.context.config.ConfigData;
import org.springframework.boot.context.config.ConfigDataLoader;
import org.springframework.boot.context.config.ConfigDataLoaderContext;
import org.springframework.boot.context.config.ConfigDataResourceNotFoundException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.logging.DeferredLogFactory;
import org.springframework.core.env.PropertySource;

import static com.alibaba.cloud.nacos.configdata.ConfigPreference.LOCAL;
import static com.alibaba.cloud.nacos.configdata.ConfigPreference.REMOTE;
import static com.alibaba.cloud.nacos.configdata.NacosConfigDataResource.NacosItemConfig;
import static org.springframework.boot.context.config.ConfigData.Option;

/**
 * {@link ConfigDataLoader} 的 Nacos 实现类。
 *
 * <p>
 * 负责通过 {@link NacosConfigDataResource} 从 Nacos 配置中心拉取并加载 {@link ConfigData}。
 *
 * @author freeman
 * @since 2021.0.1.0
 */
public class NacosConfigDataLoader implements ConfigDataLoader<NacosConfigDataResource> {

	/** 延迟初始化日志记录器（用于启动阶段配置加载日志输出）。 */
	private final Log log;

	/**
	 * 构造方法，基于延迟日志工厂初始化日志实例。
	 *
	 * @param logFactory Spring Boot 启动阶段的延迟日志工厂
	 */
	public NacosConfigDataLoader(DeferredLogFactory logFactory) {
		this.log = logFactory.getLog(getClass());
	}

	/**
	 * 加载指定 Nacos 配置资源对应的 {@link ConfigData}。
	 *
	 * @param context 配置数据加载上下文
	 * @param resource 待加载的 Nacos 配置资源描述
	 * @return 解析后的配置数据对象；当配置为可选且加载失败时返回 {@code null}
	 */
	@Override
	public ConfigData load(ConfigDataLoaderContext context,
			NacosConfigDataResource resource) {
		return doLoad(context, resource);
	}

	/**
	 * 执行从 Nacos 拉取配置、解析属性源并封装为 {@link ConfigData} 的核心流程。
	 *
	 * @param context 配置数据加载上下文
	 * @param resource 待加载的 Nacos 配置资源描述
	 * @return 解析后的 {@link ConfigData}；若资源标记为 optional 且拉取异常则返回 {@code null}
	 * @throws ConfigDataResourceNotFoundException 当配置拉取或解析失败且资源非可选时抛出
	 */
	public ConfigData doLoad(ConfigDataLoaderContext context,
			NacosConfigDataResource resource) {
		try {
			ConfigService configService = getBean(context, NacosConfigManager.class)
					.getConfigService();
			NacosConfigProperties properties = getBean(context,
					NacosConfigProperties.class);

			NacosItemConfig config = resource.getConfig();
			// 从 Nacos 服务端拉取原始配置并解析为 Spring PropertySource 列表
			List<PropertySource<?>> propertySources = pullConfig(configService,
					config.getGroup(), config.getDataId(), config.getSuffix(),
					properties.getTimeout());

			NacosPropertySource propertySource = new NacosPropertySource(propertySources,
					config.getGroup(), config.getDataId(), new Date(),
					config.isRefreshEnabled());

			// 注册到属性源仓库，便于后续动态刷新与管理
			NacosPropertySourceRepository.collectNacosPropertySource(propertySource);

			return new ConfigData(Collections.singletonList(propertySource),
					getOptions(context, resource));
		}
		catch (Exception e) {
			log.error("Error getting properties from nacos: " + resource, e);
			// 仅当该配置资源为必选时抛出异常阻断启动，optional 资源允许降级返回 null
			if (!resource.isOptional()) {
				throw new ConfigDataResourceNotFoundException(resource, e);
			}
		}
		return null;
	}

	/**
	 * 构建当前 Nacos 配置数据对应的 {@link ConfigData.Option} 选项数组。
	 *
	 * @param context 配置数据加载上下文
	 * @param resource Nacos 配置资源描述
	 * @return 配置加载选项数组
	 */
	private Option[] getOptions(ConfigDataLoaderContext context,
			NacosConfigDataResource resource) {
		List<Option> options = new ArrayList<>();
		options.add(Option.IGNORE_IMPORTS);
		options.add(Option.IGNORE_PROFILES);
		if (getPreference(context, resource) == REMOTE) {
			// 当远程配置优先时标记为 PROFILE_SPECIFIC，使其优先级高于非 profile 专属配置以完成覆盖
			// fixed https://github.com/alibaba/spring-cloud-alibaba/issues/2455
			options.add(Option.PROFILE_SPECIFIC);
		}
		return options.toArray(new Option[0]);
	}

	/**
	 * 解析配置优先级偏好（本地优先或远程优先），支持全局默认值与单资源覆盖。
	 *
	 * @param context 配置数据加载上下文
	 * @param resource Nacos 配置资源描述
	 * @return 生效的 {@link ConfigPreference} 枚举值
	 */
	private ConfigPreference getPreference(ConfigDataLoaderContext context,
			NacosConfigDataResource resource) {
		Binder binder = context.getBootstrapContext().get(Binder.class);
		String prefix = NacosPropertiesPrefixer.getPrefix(binder);

		// 读取全局配置的偏好策略，未配置时默认本地优先（LOCAL）
		ConfigPreference preference = binder
				.bind(prefix + ".config.preference", ConfigPreference.class)
				.orElse(LOCAL);
		String specificPreference = resource.getConfig().getPreference();
		if (specificPreference != null) {
			try {
				// 单个导入项显式指定了 preference 时，按大写枚举名覆盖全局设置
				preference = ConfigPreference.valueOf(specificPreference.toUpperCase(Locale.ROOT));
			}
			catch (IllegalArgumentException ignore) {
				// 遇到非法偏好配置值时忽略并回退到默认偏好，避免启动失败
				log.error(String.format(
						"illegal preference value: %s, using default preference: %s",
						specificPreference, preference));
			}
		}
		return preference;
	}

	/**
	 * 调用 Nacos {@link ConfigService} 拉取配置文本并按文件后缀解析为属性源集合。
	 *
	 * @param configService Nacos 配置服务客户端
	 * @param group 配置所属分组
	 * @param dataId 配置 Data ID
	 * @param suffix 配置格式后缀（如 yaml、properties）
	 * @param timeout 拉取超时时间（毫秒）
	 * @return 解析得到的 Spring {@link PropertySource} 列表
	 * @throws NacosException Nacos 客户端通信或服务端异常
	 * @throws IOException 配置内容解析过程中的 I/O 异常
	 */
	private List<PropertySource<?>> pullConfig(ConfigService configService, String group,
			String dataId, String suffix, long timeout)
			throws NacosException, IOException {
		String config = configService.getConfig(dataId, group, timeout);
		logLoadInfo(group, dataId, config);
		// 使用 group@dataId 作为唯一配置名以区分不同分组下的同名配置（fixed issue #2906）
		String configName = group + "@" + dataId;
		return NacosDataParserHandler.getInstance().parseNacosData(configName, config, suffix);
	}

	/**
	 * 记录 Nacos 配置拉取结果及调试级别的配置原文内容。
	 *
	 * @param group 配置所属分组
	 * @param dataId 配置 Data ID
	 * @param config 拉取到的配置内容文本（可能为 {@code null}）
	 */
	private void logLoadInfo(String group, String dataId, String config) {
		if (config != null) {
			log.info(String.format(
					"[Nacos Config] Load config[dataId=%s, group=%s] success", dataId,
					group));
		}
		else {
			log.warn(String.format("[Nacos Config] config[dataId=%s, group=%s] is empty",
					dataId, group));
		}
		// 仅在开启 DEBUG 级别时输出配置详情，避免生产日志泄露或刷屏
	}

	/**
	 * 从引导上下文（BootstrapContext）中获取已注册的 Bean 实例。
	 *
	 * @param context 配置数据加载上下文
	 * @param type 目标 Bean 类型
	 * @param <T> Bean 泛型类型
	 * @return 已注册的 Bean 实例；若未注册则返回 {@code null}
	 */
	protected <T> T getBean(ConfigDataLoaderContext context, Class<T> type) {
		if (context.getBootstrapContext().isRegistered(type)) {
			return context.getBootstrapContext().get(type);
		}
		return null;
	}

}
