package com.projectgreen.controller;

import com.projectgreen.dto.response.ApiResponse;
import com.projectgreen.dto.response.SystemStatusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@Tag(name = "System", description = "Health and system status")
public class SystemController {

    @GetMapping("/health")
    @Operation(summary = "Basic health check")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "application", "Project Green Backend",
                "time", Instant.now().toString()));
    }

    @GetMapping("/api/v1/system/status")
    @Operation(summary = "Detailed system status with module connectivity")
    public ResponseEntity<ApiResponse<SystemStatusResponse>> systemStatus() {
        Map<String, String> modules = new LinkedHashMap<>();
        modules.put("database", "UP");
        modules.put("fileStorage", "UP");
        modules.put("gisModule", "UP (mock)");
        modules.put("bhoomiIntegration", "UP (mock)");
        modules.put("mojiniIntegration", "UP (mock)");
        modules.put("eKhataIntegration", "UP (mock)");

        SystemStatusResponse status = new SystemStatusResponse(
                "Project Green Backend",
                "0.0.1-SNAPSHOT",
                "RUNNING",
                modules,
                Instant.now());

        return ResponseEntity.ok(ApiResponse.success(status, "System is operational"));
    }
}
