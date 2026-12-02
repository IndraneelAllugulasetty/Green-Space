package com.projectgreen.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LandRecordResponse(
        String sourceName,
        String sourceStatus,
        String ownerSummary,
        String khataNumber,
        String landClassification,
        String extentDisplay,
        boolean sensitiveFieldsRedacted,
        Instant retrievedAt
) {}
