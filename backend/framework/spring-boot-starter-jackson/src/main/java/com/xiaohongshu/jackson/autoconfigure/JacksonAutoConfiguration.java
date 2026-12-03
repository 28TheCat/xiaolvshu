package com.xiaohongshu.jackson.autoconfigure;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.YearMonthDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.YearMonthSerializer;
import com.xiaohongshu.jackson.constant.DateConstants;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;

import java.util.TimeZone;

@AutoConfiguration
@ConditionalOnClass(Jackson2ObjectMapperBuilderCustomizer.class)
public class JacksonAutoConfiguration {

    @Bean
    Jackson2ObjectMapperBuilderCustomizer xiaohongshuJacksonCustomizer() {
        return builder -> {
            builder.featuresToDisable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
            builder.featuresToDisable(SerializationFeature.FAIL_ON_EMPTY_BEANS);
            builder.serializers(new LocalDateTimeSerializer(DateConstants.DATE_TIME_FORMATTER));
            builder.deserializers(new LocalDateTimeDeserializer(DateConstants.DATE_TIME_FORMATTER));
            builder.serializers(new LocalDateSerializer(DateConstants.DATE_FORMATTER));
            builder.deserializers(new LocalDateDeserializer(DateConstants.DATE_FORMATTER));
            builder.serializers(new LocalTimeSerializer(DateConstants.TIME_FORMATTER));
            builder.deserializers(new LocalTimeDeserializer(DateConstants.TIME_FORMATTER));
            builder.serializers(new YearMonthSerializer(DateConstants.YEAR_MONTH_FORMATTER));
            builder.deserializers(new YearMonthDeserializer(DateConstants.YEAR_MONTH_FORMATTER));
            builder.timeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        };
    }
}
