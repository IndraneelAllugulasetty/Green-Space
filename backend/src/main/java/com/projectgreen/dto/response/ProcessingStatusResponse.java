package com.projectgreen.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ProcessingStatusResponse(
        UUID requestId,
        String status,
        int completedSteps,
        int totalSteps,
        String currentStep,
        Instant createdAt,
        Instant updatedAt
) {}
