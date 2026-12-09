package com.xiaohongshu.kv.controller;

import java.time.Instant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.xiaohongshu.kv.domain.model.KvEntry;
import com.xiaohongshu.kv.service.KvEntryService;

@RestController
@RequestMapping("/kv")
public class KvEntryController {

    private final KvEntryService service;

    public KvEntryController(KvEntryService service) {
        this.service = service;
    }

    @GetMapping("/{key}")
    public KvEntryResponse get(@PathVariable String key) {
        KvEntry entry = service.find(key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "KV key not found"));
        return KvEntryResponse.from(entry);
    }

    @PutMapping("/{key}")
    public KvEntryResponse put(@PathVariable String key, @Valid @RequestBody PutKvEntryRequest request) {
        return KvEntryResponse.from(service.put(key, request.value()));
    }

    @DeleteMapping("/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String key) {
        service.delete(key);
    }

    public record PutKvEntryRequest(@NotNull String value) {
    }

    public record KvEntryResponse(String key, String value, Instant updatedAt) {
        private static KvEntryResponse from(KvEntry entry) {
            return new KvEntryResponse(entry.getKey(), entry.getValue(), entry.getUpdatedAt());
        }
    }
}
