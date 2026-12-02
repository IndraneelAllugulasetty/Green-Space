package com.projectgreen.controller;

import com.projectgreen.dto.request.LocationValidationRequest;
import com.projectgreen.dto.response.ApiResponse;
import com.projectgreen.dto.response.LocationValidationResponse;
import com.projectgreen.service.LocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/location")
@Tag(name = "Location", description = "GPS coordinate validation")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate GPS coordinates",
            description = "Checks whether latitude/longitude are valid and optionally whether they fall within Karnataka.")
    public ResponseEntity<ApiResponse<LocationValidationResponse>> validate(
            @Valid @RequestBody LocationValidationRequest request) {

        LocationValidationResponse response = locationService.validate(request);
        String message = response.valid() ? "Coordinates are valid" : "Coordinates validation failed";

        return ResponseEntity.ok(ApiResponse.success(response, message));
    }
}
