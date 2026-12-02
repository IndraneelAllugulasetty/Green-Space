package com.projectgreen.dto.response;

public record LocationValidationResponse(
        boolean valid,
        Double latitude,
        Double longitude,
        Double accuracyMeters,
        String coordinateSource,
        String message
) {}
