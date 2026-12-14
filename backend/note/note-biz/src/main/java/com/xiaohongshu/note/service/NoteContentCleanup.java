package com.xiaohongshu.note.service;

import com.xiaohongshu.note.mapper.NoteDOMapper;
import com.xiaohongshu.note.rpc.NoteContentRpcService;
import feign.FeignException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class NoteContentCleanup {
    private static final Logger log = LoggerFactory.getLogger(NoteContentCleanup.class);
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final NoteDOMapper notes;
    private final NoteContentRpcService kv;

    public NoteContentCleanup(JdbcTemplate jdbc, PlatformTransactionManager manager,
                              NoteDOMapper notes, NoteContentRpcService kv) {
        this.jdbc = jdbc;
        this.tx = new TransactionTemplate(manager);
        this.notes = notes;
        this.kv = kv;
    }

    @Scheduled(fixedDelayString = "${note.content.cleanup-ms:30000}")
    public void clean() {
        for (String uuid : jdbc.queryForList(
                "SELECT uuid FROM t_note_content_gc WHERE retry_at <= NOW(3) ORDER BY retry_at LIMIT 50", String.class)) {
            try {
                tx.executeWithoutResult(status -> {
                    if (notes.claimVersion(uuid) == 0) return;
                    try {
                        kv.deleteNoteContent(UUID.fromString(uuid));
                    } catch (FeignException.NotFound missing) {
                        if (!missing.contentUTF8().contains("KV-20000")) throw missing;
                    }
                });
            } catch (RuntimeException failure) {
                log.warn("Failed to clean note content {}", uuid, failure);
                jdbc.update("UPDATE t_note_content_gc SET retry_at=TIMESTAMPADD(SECOND, LEAST(3600, 30 * POW(2, LEAST(attempts,7))), NOW(3)), attempts=attempts+1 WHERE uuid=?", uuid);
            }
        }
    }
}
