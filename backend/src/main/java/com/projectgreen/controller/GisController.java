package com.projectgreen.controller;

import com.projectgreen.dto.request.GisIdentifyRequest;
import com.projectgreen.dto.response.ApiResponse;
import com.projectgreen.dto.response.GisIdentifyResponse;
import com.projectgreen.integration.gis.GisIntegrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/gis")
@Tag(name = "GIS", description = "Geographic Information System parcel identification")
public class GisController {

    private final GisIntegrationService gisService;

    public GisController(GisIntegrationService gisService) {
        this.gisService = gisService;
    }

    @PostMapping("/identify")
    @Operation(summary = "Identify the land parcel at given GPS coordinates",
            description = "Uses GIS data to map coordinates to a cadastral parcel. "
                    + "GPS coordinates identify an approximate location, not a legal boundary.")
    public ResponseEntity<ApiResponse<GisIdentifyResponse>> identify(
            @Valid @RequestBody GisIdentifyRequest request) {

        GisIdentifyResponse response = gisService.identifyParcel(request.latitude(), request.longitude());
        String message = response.matched()
                ? "Parcel identified (confidence: " + response.matchConfidence() + ")"
                : "No exact parcel match found for the given coordinates";

        return ResponseEntity.ok(ApiResponse.success(response, message));
    }
}
