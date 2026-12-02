package com.projectgreen.controller;

import com.projectgreen.dto.response.ApiResponse;
import com.projectgreen.dto.response.LandRecordResponse;
import com.projectgreen.dto.response.LandResultResponse;
import com.projectgreen.entity.User;
import com.projectgreen.service.AuthService;
import com.projectgreen.service.LandProcessingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/records")
@Tag(name = "Records", description = "Land record retrieval")
public class RecordsController {

    private final LandProcessingService landProcessingService;
    private final AuthService authService;

    public RecordsController(LandProcessingService landProcessingService, AuthService authService) {
        this.landProcessingService = landProcessingService;
        this.authService = authService;
    }

    @GetMapping("/{requestId}")
    @Operation(summary = "Get land records for a processed request",
            description = "Returns Bhoomi, Mojini, and e-Khata records (where available) for a completed land request.")
    public ResponseEntity<ApiResponse<List<LandRecordResponse>>> getRecords(
            @PathVariable UUID requestId,
            Authentication authentication) {

        User user = authService.getUserByEmail(authentication.getName());
        LandResultResponse result = landProcessingService.getResult(requestId, user.getId());

        List<LandRecordResponse> records = result.landRecords() != null ? result.landRecords() : List.of();
        return ResponseEntity.ok(ApiResponse.success(records, "Land records retrieved", requestId.toString()));
    }
}
