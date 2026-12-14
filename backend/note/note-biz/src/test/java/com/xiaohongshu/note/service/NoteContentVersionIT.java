package com.xiaohongshu.note.service;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xiaohongshu.note.mapper.NoteDOMapper;
import com.xiaohongshu.note.rpc.NoteContentRpcService;
import com.xiaohongshu.note.service.impl.NoteServiceImpl;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;

@EnabledIfEnvironmentVariable(named = "XHS_P1_IT", matches = "1")
class NoteContentVersionIT {
    @Configuration
    @EnableTransactionManagement
    static class Wiring {
        @Bean
        DriverManagerDataSource ds() {
            return new DriverManagerDataSource("jdbc:mysql://127.0.0.1:13306/xhs_p1_it?allowPublicKeyRetrieval=true&useSSL=false",
                    "root", System.getenv("XHS_IT_PASSWORD"));
        }

        @Bean
        DataSourceTransactionManager manager() { return new DataSourceTransactionManager(ds()); }

        @Bean
        NoteDOMapper notes() throws Exception {
            var factory = new SqlSessionFactoryBean();
            factory.setDataSource(ds());
            factory.setMapperLocations(new ClassPathResource("mapper/NoteDOMapper.xml"));
            return new SqlSessionTemplate(factory.getObject()).getMapper(NoteDOMapper.class);
        }
    }

    static class LiveKv extends NoteContentRpcService {
        private final RestClient client = RestClient.create("http://127.0.0.1:8085/kv/note/content");
        boolean failDelete;

        LiveKv() { super(null); }

        private JsonNode post(String operation, Map<String, Object> body) {
            JsonNode result = client.post().uri("/" + operation).body(body).retrieve().body(JsonNode.class);
            assertTrue(result.path("success").asBoolean(), result.toString());
            return result.path("data");
        }

        @Override public void addNoteContent(UUID uuid, String body) {
            post("add", Map.of("uuid", uuid, "content", body));
        }

        @Override public String findNoteContent(UUID uuid) {
            return post("find", Map.of("uuid", uuid)).path("content").asText();
        }

        @Override public void deleteNoteContent(UUID uuid) {
            if (failDelete) throw new IllegalStateException("injected outage");
            post("delete", Map.of("uuid", uuid));
        }
    }

    @Test
    void rollbackAfterKvWriteAndRetryCleanup() {
        try (var ctx = new AnnotationConfigApplicationContext(Wiring.class)) {
            var manager = ctx.getBean(DataSourceTransactionManager.class);
            var tx = new TransactionTemplate(manager);
            var jdbc = new JdbcTemplate(manager.getDataSource());
            var notes = ctx.getBean(NoteDOMapper.class);
            jdbc.execute("CREATE TABLE IF NOT EXISTS t_note LIKE xiaohongshu_auth.t_note");
            if (jdbc.queryForList("SHOW COLUMNS FROM t_note LIKE 'content_version_uuid'").isEmpty()) {
                new ResourceDatabasePopulator(new ClassPathResource("db/note-content-version.sql")).execute(manager.getDataSource());
            } else {
                jdbc.execute("CREATE TABLE IF NOT EXISTS t_note_content_gc LIKE xiaohongshu_auth.t_note_content_gc");
            }
            var kv = new LiveKv();
            var service = new NoteServiceImpl(kv, notes, null, new ObjectMapper());
            var cleaner = new NoteContentCleanup(jdbc, manager, notes, kv);
            UUID id = UUID.randomUUID();
            jdbc.update("INSERT INTO t_note(id,title,creator_id,status,content_uuid) VALUES (101,'test',42,1,?)", id.toString());
            kv.addNoteContent(id, "old");
            tx.executeWithoutResult(status -> {
                service.update(42, id, "uncommitted");
                assertEquals("uncommitted", service.find(42, id).content());
                status.setRollbackOnly();
            });
            assertEquals("old", service.find(42, id).content());
            String orphan = jdbc.queryForObject("SELECT uuid FROM t_note_content_gc", String.class);
            assertEquals("uncommitted", kv.findNoteContent(UUID.fromString(orphan)));
            tx.executeWithoutResult(status -> service.update(42, id, "committed"));
            assertEquals("committed", service.find(42, id).content());
            kv.failDelete = true;
            jdbc.update("UPDATE t_note_content_gc SET retry_at=NOW()");
            cleaner.clean();
            assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM t_note_content_gc WHERE attempts=1", Integer.class));
            kv.failDelete = false;
            jdbc.update("UPDATE t_note_content_gc SET retry_at=NOW()");
            cleaner.clean();
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM t_note_content_gc", Integer.class));
            assertEquals("committed", service.find(42, id).content());
            tx.executeWithoutResult(status -> service.delete(42, id));
            jdbc.update("UPDATE t_note_content_gc SET retry_at=NOW()");
            cleaner.clean();
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM t_note_content_gc", Integer.class));
        }
    }
}
