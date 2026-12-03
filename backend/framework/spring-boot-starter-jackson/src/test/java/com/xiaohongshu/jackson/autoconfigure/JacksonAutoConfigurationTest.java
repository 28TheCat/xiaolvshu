package com.xiaohongshu.jackson.autoconfigure;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class JacksonAutoConfigurationTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    org.springframework.boot.autoconfigure.jackson.JacksonAutoConfiguration.class,
                    com.xiaohongshu.jackson.autoconfigure.JacksonAutoConfiguration.class));

    @Test
    void configuresJavaTimeAndFeatures() {
        contextRunner.run(context -> {
            ObjectMapper mapper = context.getBean(ObjectMapper.class);
            assertThat(mapper.writeValueAsString(LocalDateTime.of(2026, 11, 30, 8, 9, 10)))
                    .isEqualTo("\"2026-11-30 08:09:10\"");
            assertThat(mapper.writeValueAsString(LocalDate.of(2026, 11, 30)))
                    .isEqualTo("\"2026-11-30\"");
            assertThat(mapper.writeValueAsString(LocalTime.of(8, 9, 10))).isEqualTo("\"08:09:10\"");
            assertThat(mapper.writeValueAsString(YearMonth.of(2026, 11))).isEqualTo("\"2026-11\"");
            assertThat(mapper.readValue("{\"value\":1,\"unknown\":2}", Sample.class).value).isEqualTo(1);
            assertThat(mapper.writeValueAsString(new Object())).isEqualTo("{}");
            assertThat(mapper.getDeserializationConfig().getTimeZone().getID()).isEqualTo("Asia/Shanghai");
        });
    }

    static class Sample {
        public int value;
    }
}
