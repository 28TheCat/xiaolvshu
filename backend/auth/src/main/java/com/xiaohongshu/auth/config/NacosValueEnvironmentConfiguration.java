package com.xiaohongshu.auth.config;

import com.alibaba.nacos.api.config.annotation.NacosValue;
import java.lang.reflect.Field;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ReflectionUtils;

/**
 * Bridges the Nacos {@link NacosValue} field annotation to Spring's Config Data environment.
 * <p>
 * Spring Cloud Alibaba's Config Data integration loads Nacos values into Spring's
 * {@code Environment}, but does not process the legacy {@code @NacosValue} annotation.
 * This processor resolves annotated fields from that environment. Beans in
 * {@code @RefreshScope} are rebuilt after a Nacos refresh and receive the new value.
 */
@Configuration(proxyBeanMethods = false)
public class NacosValueEnvironmentConfiguration {

    @Bean
    static BeanPostProcessor nacosValueEnvironmentBeanPostProcessor(
            ConfigurableListableBeanFactory beanFactory) {
        return new NacosValueEnvironmentBeanPostProcessor(beanFactory);
    }

    private static final class NacosValueEnvironmentBeanPostProcessor implements BeanPostProcessor {
        private final ConfigurableListableBeanFactory beanFactory;

        private NacosValueEnvironmentBeanPostProcessor(ConfigurableListableBeanFactory beanFactory) {
            this.beanFactory = beanFactory;
        }

        @Override
        public Object postProcessBeforeInitialization(Object bean, String beanName) throws BeansException {
            ReflectionUtils.doWithFields(bean.getClass(), field -> injectValue(bean, beanName, field));
            return bean;
        }

        private void injectValue(Object bean, String beanName, Field field) {
            NacosValue annotation = field.getAnnotation(NacosValue.class);
            if (annotation == null) {
                return;
            }

            String resolvedValue = beanFactory.resolveEmbeddedValue(annotation.value());
            Object convertedValue = beanFactory.getTypeConverter()
                    .convertIfNecessary(resolvedValue, field.getType());
            ReflectionUtils.makeAccessible(field);
            try {
                field.set(bean, convertedValue);
            }
            catch (IllegalAccessException exception) {
                throw new BeanCreationException(beanName,
                        "Could not inject @NacosValue field " + field.getName(), exception);
            }
        }
    }
}
