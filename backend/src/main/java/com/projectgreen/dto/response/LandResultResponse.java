package com.projectgreen.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record LandResultResponse(
        UUID requestId,
        String status,
        PhotoInfo photo,
        LocationInfo location,
        GisIdentifyResponse parcelIdentification,
        List<LandRecordResponse> landRecords,
        List<String> warnings,
        List<ProcessingStepInfo> processingLog,
        Instant createdAt,
        Instant updatedAt
) {
    public record PhotoInfo(
            String originalFilename,
            String contentType,
            long fileSizeBytes,
            boolean exifGpsPresent,
            Instant uploadedAt
    ) {}

    public record LocationInfo(
            Double latitude,
            Double longitude,
            Double altitudeMeters,
            Double accuracyMeters,
            String coordinateSource,
            Instant captureTimestamp,
            boolean validated
    ) {}

    public record ProcessingStepInfo(
            String stepName,
            String status,
            String message,
            Long durationMs,
            Instant createdAt
    ) {}
}
