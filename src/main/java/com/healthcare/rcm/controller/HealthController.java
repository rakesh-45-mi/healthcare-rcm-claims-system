package com.healthcare.rcm.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Application status and readiness check")
public class HealthController {

    @GetMapping
    @Operation(summary = "Check API health", description = "Returns service status and current UTC timestamp.")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "healthcare-rcm-claims-system",
                "version", "1.0.0",
                "timestamp", Instant.now().toString()
        ));
    }
}
