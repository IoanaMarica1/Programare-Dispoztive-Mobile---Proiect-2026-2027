package com.wanderly.backend.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public "are you up?" check. A free host stops the backend after ~15 minutes without requests;
 * an outside pinger calling this every 10 minutes keeps it awake.
 */
@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
