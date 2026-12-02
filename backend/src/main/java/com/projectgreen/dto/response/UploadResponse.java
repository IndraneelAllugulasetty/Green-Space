package com.projectgreen.dto.response;

import java.time.Instant;
import java.util.UUID;

public record UploadResponse(
        UUID requestId,
        String status,
        String photoId,
        String originalFilename,
        long fileSizeBytes,
        Double latitude,
        Double longitude,
        boolean exifGpsDetected,
        Instant uploadedAt,
        String message
) {}
