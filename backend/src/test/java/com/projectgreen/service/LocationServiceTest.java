package com.projectgreen.service;

import com.projectgreen.dto.request.LocationValidationRequest;
import com.projectgreen.dto.response.LocationValidationResponse;
import com.projectgreen.repository.LandRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class LocationServiceTest {

    @Mock private LandRequestRepository landRequestRepository;
    @Mock private ProcessingLogService logService;

    @InjectMocks
    private LocationService locationService;

    @Test
    void validate_validKarnatakaCoordinates_returnsValid() {
        LocationValidationRequest request = new LocationValidationRequest(
                12.2958, 76.6394, 5.0, null, null, "CLIENT_GPS");

        LocationValidationResponse response = locationService.validate(request);

        assertTrue(response.valid());
        assertTrue(response.message().contains("Karnataka"));
    }

    @Test
    void validate_validButOutsideKarnataka_returnsValidWithWarning() {
        LocationValidationRequest request = new LocationValidationRequest(
                28.6139, 77.2090, null, null, null, null); // Delhi

        LocationValidationResponse response = locationService.validate(request);

        assertTrue(response.valid());
        assertTrue(response.message().contains("outside Karnataka"));
    }

    @Test
    void validate_invalidLatitude_returnsInvalid() {
        LocationValidationRequest request = new LocationValidationRequest(
                91.0, 76.0, null, null, null, null);

        LocationValidationResponse response = locationService.validate(request);

        assertFalse(response.valid());
    }

    @Test
    void validate_nullCoordinates_returnsInvalid() {
        LocationValidationRequest request = new LocationValidationRequest(
                null, null, null, null, null, null);

        LocationValidationResponse response = locationService.validate(request);

        assertFalse(response.valid());
    }

    @Test
    void validate_boundaryValues_returnsValid() {
        LocationValidationRequest request = new LocationValidationRequest(
                90.0, 180.0, null, null, null, null);

        LocationValidationResponse response = locationService.validate(request);

        assertTrue(response.valid());
    }

    @Test
    void validate_negativeBoundary_returnsValid() {
        LocationValidationRequest request = new LocationValidationRequest(
                -90.0, -180.0, null, null, null, null);

        LocationValidationResponse response = locationService.validate(request);

        assertTrue(response.valid());
    }
}
