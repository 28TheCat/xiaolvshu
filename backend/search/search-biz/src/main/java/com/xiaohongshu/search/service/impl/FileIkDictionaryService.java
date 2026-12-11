package com.xiaohongshu.search.service.impl;

import com.xiaohongshu.search.api.IkDictionaryView;
import com.xiaohongshu.search.service.IkDictionaryService;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** File-backed word list, served in the line format consumed by IK's remote dictionary monitor. */
@Service
public class FileIkDictionaryService implements IkDictionaryService {
    private final Path dictionaryPath;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private volatile Snapshot snapshot = new Snapshot(List.of(), Instant.EPOCH, etag(""));

    public FileIkDictionaryService(@Value("${search.ik.dictionary-path:./backend/data/ik/custom.dic}") String path) {
        this.dictionaryPath = Path.of(path).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void load() {
        lock.writeLock().lock();
        try {
            Files.createDirectories(dictionaryPath.getParent());
            if (!Files.exists(dictionaryPath)) {
                Files.createFile(dictionaryPath);
            }
            List<String> words = parse(Files.readString(dictionaryPath, StandardCharsets.UTF_8));
            Instant updatedAt = Files.getLastModifiedTime(dictionaryPath).toInstant();
            snapshot = new Snapshot(words, updatedAt, etag(String.join("\n", words)));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to load custom IK dictionary: " + dictionaryPath, exception);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public IkDictionaryView getDictionary() {
        Snapshot current = snapshot;
        return new IkDictionaryView(current.words(), current.words().size(), current.etag(), current.updatedAt());
    }

    @Override
    public IkDictionaryView replaceDictionary(Iterable<String> words) {
        List<String> normalized = normalize(words);
        String contents = normalized.isEmpty() ? "" : String.join("\n", normalized) + "\n";
        String nextEtag = etag(String.join("\n", normalized));

        lock.writeLock().lock();
        try {
            Snapshot current = snapshot;
            if (current.etag().equals(nextEtag)) {
                return getDictionary();
            }
            Instant now = Instant.now();
            Path temporary = Files.createTempFile(dictionaryPath.getParent(), "custom-ik-", ".tmp");
            try {
                Files.writeString(temporary, contents, StandardCharsets.UTF_8);
                try {
                    Files.move(temporary, dictionaryPath, StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(temporary, dictionaryPath, StandardCopyOption.REPLACE_EXISTING);
                }
                now = Files.getLastModifiedTime(dictionaryPath).toInstant();
            } finally {
                Files.deleteIfExists(temporary);
            }
            snapshot = new Snapshot(normalized, now, nextEtag);
            return getDictionary();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to persist custom IK dictionary: " + dictionaryPath, exception);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public String getRemoteDictionary() {
        return String.join("\n", snapshot.words());
    }

    @Override
    public long getLastModified() {
        return snapshot.updatedAt().toEpochMilli();
    }

    @Override
    public String getEtag() {
        return snapshot.etag();
    }

    private static List<String> parse(String content) {
        if (content.isBlank()) {
            return List.of();
        }
        return normalize(List.of(content.split("\\R")));
    }

    private static List<String> normalize(Iterable<String> words) {
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        for (String word : words) {
            if (word == null) {
                continue;
            }
            String value = word.strip();
            if (!value.isEmpty()) {
                if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
                    throw new IllegalArgumentException("Each IK dictionary word must be on a single line");
                }
                normalized.add(value);
            }
        }
        return List.copyOf(new ArrayList<>(normalized));
    }

    private static String etag(String contents) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(contents.getBytes(StandardCharsets.UTF_8));
            return "\"" + HexFormat.of().formatHex(digest) + "\"";
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private record Snapshot(List<String> words, Instant updatedAt, String etag) {
    }
}
