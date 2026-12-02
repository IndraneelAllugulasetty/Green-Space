package com.projectgreen.service;

import com.projectgreen.dto.response.GisIdentifyResponse;
import com.projectgreen.dto.response.LandRecordResponse;
import com.projectgreen.dto.response.LandResultResponse;
import com.projectgreen.entity.LandRequest;
import com.projectgreen.entity.User;
import com.projectgreen.exception.ResourceNotFoundException;
import com.projectgreen.integration.bhoomi.BhoomiIntegrationService;
import com.projectgreen.integration.ekhata.EKhataIntegrationService;
import com.projectgreen.integration.gis.GisIntegrationService;
import com.projectgreen.integration.mojini.MojiniIntegrationService;
import com.projectgreen.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LandProcessingServiceTest {

    @Mock private LandRequestRepository landRequestRepository;
    @Mock private ParcelInformationRepository parcelInfoRepository;
    @Mock private LandRecordRepository landRecordRepository;
    @Mock private GisIntegrationService gisService;
    @Mock private BhoomiIntegrationService bhoomiService;
    @Mock private MojiniIntegrationService mojiniService;
    @Mock private EKhataIntegrationService eKhataService;
    @Mock private ProcessingLogService logService;

    @InjectMocks
    private LandProcessingService landProcessingService;

    private LandRequest testRequest;
    private UUID testRequestId;

    @BeforeEach
    void setUp() {
        testRequestId = UUID.randomUUID();
        User user = new User();
        user.setId(1L);

        testRequest = new LandRequest();
        testRequest.setId(1L);
        testRequest.setRequestId(testRequestId);
        testRequest.setUser(user);
        testRequest.setLatitude(12.2958);
        testRequest.setLongitude(76.6394);
        testRequest.setStatus(LandRequest.ProcessingStatus.RECEIVED);
    }

    @Test
    void processRequest_fullWorkflow_completesSuccessfully() {
        when(landRequestRepository.findByRequestIdAndUserId(testRequestId, 1L))
                .thenReturn(Optional.of(testRequest));
        when(parcelInfoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(landRecordRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(landRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // GIS returns a match
        GisIdentifyResponse gisResponse = new GisIdentifyResponse(
                true, "PROXIMATE_PARCEL", "142", "3A", "MYS-142/3A",
                "Hootagalli", "Kasaba", "Mysuru", "Mysuru", "Karnataka",
                4046.86, true, "MOCK_GIS", "Mock data", Instant.now());
        when(gisService.identifyParcel(anyDouble(), anyDouble())).thenReturn(gisResponse);

        // Land records succeed
        when(bhoomiService.fetchRtcRecord(any(), any(), any(), any(), any()))
                .thenReturn(new LandRecordResponse("BHOOMI", "AVAILABLE", "Owner", "K-142", "Agricultural", "1 Acre", true, Instant.now()));
        when(mojiniService.fetchSurveyData(any(), any(), any(), any()))
                .thenReturn(new LandRecordResponse("MOJINI", "AVAILABLE", null, null, null, "4046 sqm", false, Instant.now()));
        when(eKhataService.fetchPropertyData(any(), any(), any(), any()))
                .thenReturn(new LandRecordResponse("EKHATA", "NOT_APPLICABLE", null, null, null, null, false, Instant.now()));

        LandResultResponse result = landProcessingService.processRequest(testRequestId, 1L);

        assertNotNull(result);
        assertEquals(testRequestId, result.requestId());
        assertNotNull(result.parcelIdentification());
        assertTrue(result.parcelIdentification().matched());
        assertNotNull(result.landRecords());
        assertEquals(3, result.landRecords().size());
    }

    @Test
    void processRequest_notFound_throwsException() {
        UUID unknownId = UUID.randomUUID();
        when(landRequestRepository.findByRequestIdAndUserId(unknownId, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                landProcessingService.processRequest(unknownId, 1L));
    }

    @Test
    void processRequest_gisFailure_returnsFailedStatus() {
        when(landRequestRepository.findByRequestIdAndUserId(testRequestId, 1L))
                .thenReturn(Optional.of(testRequest));
        when(landRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        when(gisService.identifyParcel(anyDouble(), anyDouble()))
                .thenThrow(new RuntimeException("GIS service unavailable"));

        LandResultResponse result = landProcessingService.processRequest(testRequestId, 1L);

        assertEquals("FAILED", result.status());
        assertNotNull(result.warnings());
        assertTrue(result.warnings().stream().anyMatch(w -> w.contains("GIS")));
    }

    @Test
    void processRequest_partialLandRecordFailure_returnsPartialSuccess() {
        when(landRequestRepository.findByRequestIdAndUserId(testRequestId, 1L))
                .thenReturn(Optional.of(testRequest));
        when(parcelInfoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(landRecordRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(landRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        GisIdentifyResponse gisResponse = new GisIdentifyResponse(
                true, "PROXIMATE_PARCEL", "142", "3A", "MYS-142/3A",
                "Hootagalli", "Kasaba", "Mysuru", "Mysuru", "Karnataka",
                4046.86, true, "MOCK_GIS", "Mock data", Instant.now());
        when(gisService.identifyParcel(anyDouble(), anyDouble())).thenReturn(gisResponse);

        // Bhoomi succeeds, Mojini fails, eKhata succeeds
        when(bhoomiService.fetchRtcRecord(any(), any(), any(), any(), any()))
                .thenReturn(new LandRecordResponse("BHOOMI", "AVAILABLE", "Owner", "K-142", "Agricultural", "1 Acre", true, Instant.now()));
        when(mojiniService.fetchSurveyData(any(), any(), any(), any()))
                .thenThrow(new RuntimeException("Mojini service timeout"));
        when(eKhataService.fetchPropertyData(any(), any(), any(), any()))
                .thenReturn(new LandRecordResponse("EKHATA", "NOT_APPLICABLE", null, null, null, null, false, Instant.now()));

        LandResultResponse result = landProcessingService.processRequest(testRequestId, 1L);

        assertEquals("PARTIAL_SUCCESS", result.status());
        assertEquals(3, result.landRecords().size());
    }

    @Test
    void processRequest_noCoordinates_throwsProcessingException() {
        testRequest.setLatitude(null);
        testRequest.setLongitude(null);
        when(landRequestRepository.findByRequestIdAndUserId(testRequestId, 1L))
                .thenReturn(Optional.of(testRequest));

        assertThrows(com.projectgreen.exception.ProcessingException.class, () ->
                landProcessingService.processRequest(testRequestId, 1L));
    }
}
