package com.xiaohongshu.kv.domain.repository;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.cassandra.DataCassandraTest;
import org.springframework.context.annotation.Import;

import com.xiaohongshu.common.util.JsonUtils;
import com.xiaohongshu.kv.config.CassandraConfig;
import com.xiaohongshu.kv.domain.dataobject.NoteContentDO;

@DataCassandraTest
@Import(CassandraConfig.class)
class NoteContentRepositoryTest {

    private static final Logger log = LoggerFactory.getLogger(NoteContentRepositoryTest.class);
    private static final UUID NOTE_CONTENT_ID =
            UUID.fromString("ff6c99af-caea-4cdb-ae55-c7f31bccb5fb");

    @Autowired
    private NoteContentRepository noteContentRepository;

    @Test
    void testSelect() {
        var optional = noteContentRepository.findById(NOTE_CONTENT_ID);

        assertTrue(optional.isPresent(), "Cassandra 中不存在正文 ID: " + NOTE_CONTENT_ID);
        NoteContentDO noteContentDO = optional.orElseThrow();
        log.info("查询结果：{}", JsonUtils.toJsonString(noteContentDO));
    }
}
