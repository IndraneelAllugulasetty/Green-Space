package com.projectgreen.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GisIdentifyResponse(
        boolean matched,
        String matchConfidence,
        String surveyNumber,
        String hissaNumber,
        String parcelId,
        String village,
        String hobli,
        String taluk,
        String district,
        String state,
        Double approximateAreaSqMeters,
        boolean boundaryAvailable,
        String gisSource,
        String note,
        Instant retrievedAt
) {}
