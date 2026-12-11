package com.xiaohongshu.auth;

import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class MyBatisIntegrationTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private SampleMapper mapper;

    @Test
    void loadsXmlMapperAndMapsColumns() {
        jdbc.execute("CREATE TABLE IF NOT EXISTS mybatis_test (id INT PRIMARY KEY, display_name VARCHAR(100))");
        jdbc.update("DELETE FROM mybatis_test");
        jdbc.update("INSERT INTO mybatis_test (id, display_name) VALUES (?, ?)", 1, "MyBatis");
        assertThat(mapper.findName(1)).isEqualTo("MyBatis");
        assertThat(mapper.find(1).getDisplayName()).isEqualTo("MyBatis");
    }

    @Mapper
    interface SampleMapper {
        String findName(int id);
        Sample find(int id);
    }

    public static class Sample {
        private String displayName;
        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
    }
}
