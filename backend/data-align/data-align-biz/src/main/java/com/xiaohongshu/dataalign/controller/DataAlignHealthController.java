package com.xiaohongshu.dataalign.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DataAlignHealthController {

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("service", "data-align", "status", "UP");
    }
}
