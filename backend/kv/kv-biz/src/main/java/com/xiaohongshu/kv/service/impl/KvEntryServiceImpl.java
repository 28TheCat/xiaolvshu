package com.xiaohongshu.kv.service.impl;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import com.xiaohongshu.kv.service.KvEntryService;

import com.xiaohongshu.kv.domain.model.KvEntry;
import com.xiaohongshu.kv.domain.repository.KvEntryRepository;

@Service
public class KvEntryServiceImpl implements KvEntryService {

    private final KvEntryRepository repository;

    public KvEntryServiceImpl(KvEntryRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<KvEntry> find(String key) {
        return repository.findById(key);
    }

    @Override
    public KvEntry put(String key, String value) {
        return repository.save(new KvEntry(key, value, Instant.now()));
    }

    @Override
    public void delete(String key) {
        repository.deleteById(key);
    }
}
