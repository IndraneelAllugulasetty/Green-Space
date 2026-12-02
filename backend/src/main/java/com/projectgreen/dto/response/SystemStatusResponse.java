package com.projectgreen.dto.response;

import java.time.Instant;
import java.util.Map;

public record SystemStatusResponse(
        String applicationName,
        String version,
        String status,
        Map<String, String> moduleStatuses,
        Instant serverTime
) {}
