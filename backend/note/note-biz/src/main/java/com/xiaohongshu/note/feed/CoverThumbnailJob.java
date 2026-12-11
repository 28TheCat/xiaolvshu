package com.xiaohongshu.note.feed;

import com.xiaohongshu.note.mapper.NoteDOMapper;
import com.xiaohongshu.note.model.dataobject.NoteDO;
import com.xiaohongshu.storage.api.FileFeignApi;
import com.xiaohongshu.storage.dto.CoverThumbnail;
import jakarta.annotation.PreDestroy;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Prepares new and existing public covers independently of feed requests. */
@Slf4j
@Component
@ConditionalOnProperty(name = "note.cover-thumbnail.enabled", havingValue = "true", matchIfMissing = true)
class CoverThumbnailJob {
    private static final int BATCH_SIZE = 20;
    private final NoteDOMapper notes;
    private final FileFeignApi storage;
    private final CoverThumbnailIndex ready;
    private final AtomicBoolean preparing = new AtomicBoolean();
    private final java.util.concurrent.ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "note-cover-thumbnail");
        thread.setDaemon(true);
        return thread;
    });
    private long beforeId = Long.MAX_VALUE;

    CoverThumbnailJob(NoteDOMapper notes, FileFeignApi storage, CoverThumbnailIndex ready) {
        this.notes = notes;
        this.storage = storage;
        this.ready = ready;
    }

    @Scheduled(initialDelay = 5_000, fixedDelayString = "${note.cover-thumbnail.scan-delay-ms:30000}")
    void prepareBatch() {
        if (!preparing.compareAndSet(false, true)) return;
        worker.execute(() -> {
            try {
                scan();
            } catch (RuntimeException failure) {
                log.warn("Cover backfill could not finish: {}", failure.getClass().getSimpleName());
            } finally {
                preparing.set(false);
            }
        });
    }

    @PreDestroy
    void stop() {
        worker.shutdownNow();
    }

    private void scan() {
        var batch = notes.selectPublicCoversBefore(beforeId, BATCH_SIZE);
        if (batch.isEmpty()) {
            beforeId = Long.MAX_VALUE;
            return;
        }
        var sources = batch.stream().map(NoteDO::getImgUris).map(CoverThumbnailJob::firstImage)
                .filter(Objects::nonNull).distinct().toList();
        var existing = ready.findReady(sources);
        int prepared = 0;
        int failed = 0;
        for (String source : sources) {
            if (existing.containsKey(source)) continue;
            CoverThumbnail cover = CoverThumbnail.from(source);
            if (cover == null) continue;
            try {
                var response = storage.prepareCover(source);
                if (response != null && response.isSuccess() && cover.id().equals(response.getData())) {
                    ready.markReady(cover.id());
                    prepared++;
                } else {
                    failed++;
                }
            } catch (RuntimeException failure) {
                failed++;
            }
        }
        if (prepared > 0 || failed > 0) log.info("Cover backfill prepared={}, failed={}", prepared, failed);
        beforeId = batch.size() < BATCH_SIZE ? Long.MAX_VALUE : batch.get(batch.size() - 1).getId();
    }

    private static String firstImage(String images) {
        return Arrays.stream(images.split(",")).map(String::strip).filter(part -> !part.isEmpty())
                .findFirst().orElse(null);
    }
}
