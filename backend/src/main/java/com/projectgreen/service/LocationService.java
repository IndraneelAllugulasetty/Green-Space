package com.projectgreen.service;

import com.projectgreen.dto.request.LocationValidationRequest;
import com.projectgreen.dto.response.LocationValidationResponse;
import com.projectgreen.entity.LandRequest;
import com.projectgreen.exception.ResourceNotFoundException;
import com.projectgreen.repository.LandRequestRepository;
import com.projectgreen.util.CoordinateValidator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class LocationService {

    private final LandRequestRepository landRequestRepository;
    private final ProcessingLogService logService;

    public LocationService(LandRequestRepository landRequestRepository,
                           ProcessingLogService logService) {
        this.landRequestRepository = landRequestRepository;
        this.logService = logService;
    }

    public LocationValidationResponse validate(LocationValidationRequest request) {
        try {
            CoordinateValidator.validate(request.latitude(), request.longitude());
        } catch (Exception e) {
            return new LocationValidationResponse(
                    false, request.latitude(), request.longitude(),
                    request.accuracyMeters(), request.source(), e.getMessage());
        }

        boolean withinKarnataka = CoordinateValidator.isWithinKarnataka(
                request.latitude(), request.longitude());

        String message = withinKarnataka
                ? "Coordinates are valid and within Karnataka"
                : "Coordinates are valid but appear to be outside Karnataka. "
                + "Land records may not be available for this location.";

        return new LocationValidationResponse(
                true, request.latitude(), request.longitude(),
                request.accuracyMeters(),
                request.source() != null ? request.source() : "CLIENT_GPS",
                message);
    }

    @Transactional
    public LocationValidationResponse validateAndSave(UUID requestId,
                                                       LocationValidationRequest request) {
        LandRequest landRequest = landRequestRepository.findByRequestId(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Land request not found: " + requestId));

        LocationValidationResponse validation = validate(request);

        if (validation.valid()) {
            landRequest.setLatitude(request.latitude());
            landRequest.setLongitude(request.longitude());
            landRequest.setAltitudeMeters(request.altitudeMeters());
            landRequest.setAccuracyMeters(request.accuracyMeters());
            landRequest.setCoordinateSource(request.source() != null ? request.source() : "CLIENT_GPS");
            landRequest.setCaptureTimestamp(request.captureTimestamp());
            landRequest.setLocationValidated(true);
            landRequest.setStatus(LandRequest.ProcessingStatus.LOCATION_RESOLVED);
            landRequestRepository.save(landRequest);

            logService.log(landRequest, "LOCATION_VALIDATION", "SUCCESS",
                    validation.message(), null);
        } else {
            logService.log(landRequest, "LOCATION_VALIDATION", "FAILED",
                    validation.message(), null);
        }

        return validation;
    }
}
