package com.xiaohongshu.idgenerator.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// The Leaf service runs without the common starter.
@RestController
@ConditionalOnProperty(name = "xhs.dev.readiness", havingValue = "true")
public record DevReadinessController(ApplicationAvailability availability) {
    @GetMapping("/_dev/ready")
    public ResponseEntity<String> ready() {
        return availability.getReadinessState() == ReadinessState.ACCEPTING_TRAFFIC
                ? ResponseEntity.ok("distributed-id-generator") : ResponseEntity.status(503).build();
    }
}
