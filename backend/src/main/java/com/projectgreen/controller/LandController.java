package com.projectgreen.controller;

import com.projectgreen.dto.response.*;
import com.projectgreen.entity.User;
import com.projectgreen.service.AuthService;
import com.projectgreen.service.LandProcessingService;
import com.projectgreen.service.PhotoUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/land")
@Tag(name = "Land", description = "Photograph upload, processing, status, and results")
public class LandController {

    private final PhotoUploadService photoUploadService;
    private final LandProcessingService landProcessingService;
    private final AuthService authService;

    public LandController(PhotoUploadService photoUploadService,
                          LandProcessingService landProcessingService,
                          AuthService authService) {
        this.photoUploadService = photoUploadService;
        this.landProcessingService = landProcessingService;
        this.authService = authService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a geotagged land photograph",
            description = "Accepts a JPEG/PNG/WebP image with GPS coordinates. Returns a request ID for tracking.")
    public ResponseEntity<ApiResponse<UploadResponse>> upload(
            @Parameter(description = "Land photograph") @RequestParam("photo") MultipartFile photo,
            @Parameter(description = "GPS latitude") @RequestParam("latitude") Double latitude,
            @Parameter(description = "GPS longitude") @RequestParam("longitude") Double longitude,
            @Parameter(description = "Capture timestamp (ISO-8601)") @RequestParam(value = "captureTimestamp", required = false) Instant captureTimestamp,
            Authentication authentication) {

        User user = authService.getUserByEmail(authentication.getName());
        UploadResponse response = photoUploadService.uploadPhoto(photo, latitude, longitude, captureTimestamp, user);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Photo uploaded successfully", response.requestId().toString()));
    }

    @PostMapping("/process/{requestId}")
    @Operation(summary = "Process a land request",
            description = "Triggers GIS identification and land-record retrieval for a previously uploaded photograph.")
    public ResponseEntity<ApiResponse<LandResultResponse>> process(
            @PathVariable UUID requestId,
            Authentication authentication) {

        User user = authService.getUserByEmail(authentication.getName());
        LandResultResponse result = landProcessingService.processRequest(requestId, user.getId());

        return ResponseEntity.ok(ApiResponse.success(result, "Processing complete", requestId.toString()));
    }

    @GetMapping("/status/{requestId}")
    @Operation(summary = "Check the processing status of a land request")
    public ResponseEntity<ApiResponse<ProcessingStatusResponse>> status(
            @PathVariable UUID requestId,
            Authentication authentication) {

        User user = authService.getUserByEmail(authentication.getName());
        ProcessingStatusResponse status = landProcessingService.getStatus(requestId, user.getId());

        return ResponseEntity.ok(ApiResponse.success(status, "Status retrieved", requestId.toString()));
    }

    @GetMapping("/result/{requestId}")
    @Operation(summary = "Get the full result of a processed land request")
    public ResponseEntity<ApiResponse<LandResultResponse>> result(
            @PathVariable UUID requestId,
            Authentication authentication) {

        User user = authService.getUserByEmail(authentication.getName());
        LandResultResponse result = landProcessingService.getResult(requestId, user.getId());

        return ResponseEntity.ok(ApiResponse.success(result, "Result retrieved", requestId.toString()));
    }

    @GetMapping("/history")
    @Operation(summary = "Get all land requests for the current user")
    public ResponseEntity<ApiResponse<List<LandResultResponse>>> history(Authentication authentication) {

        User user = authService.getUserByEmail(authentication.getName());
        List<LandResultResponse> history = landProcessingService.getHistory(user.getId());

        return ResponseEntity.ok(ApiResponse.success(history, "History retrieved"));
    }
}
