package com.xiaohongshu.common.health;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "xhs.dev.readiness", havingValue = "true")
public class DevReadinessController {
    private final ApplicationAvailability availability;
    private final String service;

    public DevReadinessController(ApplicationAvailability availability,
                                  @Value("${spring.application.name}") String service) {
        this.availability = availability;
        this.service = service;
    }

    @GetMapping("/_dev/ready")
    public ResponseEntity<String> ready() {
        return availability.getReadinessState() == ReadinessState.ACCEPTING_TRAFFIC
                ? ResponseEntity.ok(service) : ResponseEntity.status(503).build();
    }
}
