package com.projectgreen.service;

import com.projectgreen.dto.response.*;
import com.projectgreen.entity.*;
import com.projectgreen.exception.ProcessingException;
import com.projectgreen.exception.ResourceNotFoundException;
import com.projectgreen.integration.bhoomi.BhoomiIntegrationService;
import com.projectgreen.integration.ekhata.EKhataIntegrationService;
import com.projectgreen.integration.gis.GisIntegrationService;
import com.projectgreen.integration.mojini.MojiniIntegrationService;
import com.projectgreen.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Central orchestrator: photograph → GIS → land records → structured result.
 */
@Service
public class LandProcessingService {

    private static final Logger log = LoggerFactory.getLogger(LandProcessingService.class);

    private final LandRequestRepository landRequestRepository;
    private final ParcelInformationRepository parcelInfoRepository;
    private final LandRecordRepository landRecordRepository;
    private final GisIntegrationService gisService;
    private final BhoomiIntegrationService bhoomiService;
    private final MojiniIntegrationService mojiniService;
    private final EKhataIntegrationService eKhataService;
    private final ProcessingLogService logService;

    public LandProcessingService(LandRequestRepository landRequestRepository,
                                  ParcelInformationRepository parcelInfoRepository,
                                  LandRecordRepository landRecordRepository,
                                  GisIntegrationService gisService,
                                  BhoomiIntegrationService bhoomiService,
                                  MojiniIntegrationService mojiniService,
                                  EKhataIntegrationService eKhataService,
                                  ProcessingLogService logService) {
        this.landRequestRepository = landRequestRepository;
        this.parcelInfoRepository = parcelInfoRepository;
        this.landRecordRepository = landRecordRepository;
        this.gisService = gisService;
        this.bhoomiService = bhoomiService;
        this.mojiniService = mojiniService;
        this.eKhataService = eKhataService;
        this.logService = logService;
    }

    // ==================== PROCESS ====================

    @Transactional
    public LandResultResponse processRequest(UUID requestId, Long userId) {
        LandRequest request = landRequestRepository.findByRequestIdAndUserId(requestId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Land request not found: " + requestId));

        if (request.getLatitude() == null || request.getLongitude() == null) {
            throw new ProcessingException("No coordinates available for this request. Upload a photo with GPS coordinates first.");
        }

        List<String> warnings = new ArrayList<>();
        long overallStart = System.currentTimeMillis();

        // ---- Step 1: Validate coordinates ----
        request.setStatus(LandRequest.ProcessingStatus.VALIDATED);
        request.setLocationValidated(true);
        logService.log(request, "VALIDATION", "SUCCESS", "Coordinates validated", null);

        // ---- Step 2: GIS parcel identification ----
        GisIdentifyResponse gisResult;
        long gisStart = System.currentTimeMillis();
        try {
            gisResult = gisService.identifyParcel(request.getLatitude(), request.getLongitude());
            logService.log(request, "GIS_IDENTIFICATION", "SUCCESS",
                    "Parcel identification completed. Matched: " + gisResult.matched(),
                    System.currentTimeMillis() - gisStart);
        } catch (Exception e) {
            log.error("GIS identification failed for request {}: {}", requestId, e.getMessage());
            logService.log(request, "GIS_IDENTIFICATION", "FAILED", e.getMessage(),
                    System.currentTimeMillis() - gisStart);
            request.setStatus(LandRequest.ProcessingStatus.FAILED);
            landRequestRepository.save(request);
            warnings.add("GIS module failed: " + e.getMessage());
            return buildResult(request, null, List.of(), warnings);
        }

        // Save parcel information
        ParcelInformation parcelInfo = saveParcelInfo(request, gisResult);

        if (gisResult.matched()) {
            request.setStatus(LandRequest.ProcessingStatus.PARCEL_IDENTIFIED);
        } else {
            request.setStatus(LandRequest.ProcessingStatus.APPROXIMATE_LOCATION_ONLY);
            warnings.add("No exact parcel match found. Showing approximate location only.");
        }

        // ---- Step 3: Land record retrieval (only if parcel was identified) ----
        List<LandRecordResponse> recordResponses = new ArrayList<>();

        if (gisResult.matched() && gisResult.surveyNumber() != null) {
            // Bhoomi
            recordResponses.add(fetchAndSave(request, "BHOOMI", () ->
                    bhoomiService.fetchRtcRecord(
                            gisResult.surveyNumber(), gisResult.hissaNumber(),
                            gisResult.village(), gisResult.taluk(), gisResult.district()),
                    warnings));

            // Mojini
            recordResponses.add(fetchAndSave(request, "MOJINI", () ->
                    mojiniService.fetchSurveyData(
                            gisResult.surveyNumber(),
                            gisResult.village(), gisResult.taluk(), gisResult.district()),
                    warnings));

            // e-Khata
            recordResponses.add(fetchAndSave(request, "EKHATA", () ->
                    eKhataService.fetchPropertyData(
                            gisResult.surveyNumber(),
                            gisResult.village(), gisResult.taluk(), gisResult.district()),
                    warnings));

            request.setStatus(LandRequest.ProcessingStatus.LAND_RECORDS_RETRIEVED);
        } else {
            warnings.add("Land records not retrieved because no reliable parcel match was found.");
        }

        // ---- Determine final status ----
        boolean allSuccess = recordResponses.stream()
                .allMatch(r -> "AVAILABLE".equals(r.sourceStatus()) || "NOT_APPLICABLE".equals(r.sourceStatus()));
        boolean anyFailed = recordResponses.stream()
                .anyMatch(r -> "FAILED".equals(r.sourceStatus()));

        if (gisResult.matched() && allSuccess && !recordResponses.isEmpty()) {
            request.setStatus(LandRequest.ProcessingStatus.COMPLETED);
        } else if (anyFailed || !gisResult.matched()) {
            request.setStatus(LandRequest.ProcessingStatus.PARTIAL_SUCCESS);
        }

        landRequestRepository.save(request);

        long totalDuration = System.currentTimeMillis() - overallStart;
        logService.log(request, "ORCHESTRATION_COMPLETE", request.getStatus().name(),
                "Total processing time: " + totalDuration + " ms", totalDuration);

        return buildResult(request, gisResult, recordResponses, warnings);
    }

    // ==================== STATUS / RESULT / HISTORY ====================

    public ProcessingStatusResponse getStatus(UUID requestId, Long userId) {
        LandRequest req = landRequestRepository.findByRequestIdAndUserId(requestId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Land request not found: " + requestId));

        int completed = switch (req.getStatus()) {
            case RECEIVED -> 1;
            case VALIDATED, LOCATION_RESOLVED -> 2;
            case PARCEL_IDENTIFIED, APPROXIMATE_LOCATION_ONLY -> 3;
            case LAND_RECORDS_RETRIEVED -> 4;
            case PARTIAL_SUCCESS, COMPLETED -> 5;
            case FAILED -> 0;
        };

        return new ProcessingStatusResponse(
                req.getRequestId(), req.getStatus().name(),
                completed, 5, req.getStatus().name(),
                req.getCreatedAt(), req.getUpdatedAt());
    }

    public LandResultResponse getResult(UUID requestId, Long userId) {
        LandRequest req = landRequestRepository.findByRequestIdAndUserId(requestId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Land request not found: " + requestId));

        GisIdentifyResponse gisResponse = null;
        ParcelInformation pi = req.getParcelInformation();
        if (pi != null) {
            gisResponse = new GisIdentifyResponse(
                    pi.isMatched(), pi.getMatchConfidence(), pi.getSurveyNumber(),
                    pi.getHissaNumber(), pi.getParcelId(), pi.getVillage(), pi.getHobli(),
                    pi.getTaluk(), pi.getDistrict(), pi.getState(),
                    pi.getApproximateAreaSqMeters(),
                    pi.getBoundaryData() != null, pi.getGisSource(), pi.getNote(),
                    pi.getRetrievedAt());
        }

        List<LandRecordResponse> records = req.getLandRecords().stream()
                .map(lr -> new LandRecordResponse(
                        lr.getSourceName(), lr.getSourceStatus().name(), lr.getOwnerSummary(),
                        lr.getKhataNumber(), lr.getLandClassification(), lr.getExtentDisplay(),
                        lr.isSensitiveFieldsRedacted(), lr.getRetrievedAt()))
                .toList();

        return buildResult(req, gisResponse, records, List.of());
    }

    public List<LandResultResponse> getHistory(Long userId) {
        List<LandRequest> requests = landRequestRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return requests.stream().map(req -> {
            // Lightweight summary (no nested records)
            return new LandResultResponse(
                    req.getRequestId(), req.getStatus().name(),
                    null, // skip photo info for list
                    new LandResultResponse.LocationInfo(
                            req.getLatitude(), req.getLongitude(), req.getAltitudeMeters(),
                            req.getAccuracyMeters(), req.getCoordinateSource(),
                            req.getCaptureTimestamp(), req.isLocationValidated()),
                    null, null, null, null,
                    req.getCreatedAt(), req.getUpdatedAt());
        }).toList();
    }

    // ==================== HELPERS ====================

    @FunctionalInterface
    private interface RecordFetcher {
        LandRecordResponse fetch();
    }

    private LandRecordResponse fetchAndSave(LandRequest request, String sourceName,
                                             RecordFetcher fetcher, List<String> warnings) {
        long start = System.currentTimeMillis();
        try {
            LandRecordResponse response = fetcher.fetch();
            saveLandRecord(request, response);
            logService.log(request, sourceName + "_RETRIEVAL", response.sourceStatus(),
                    "Retrieved from " + sourceName, System.currentTimeMillis() - start);
            return response;
        } catch (Exception e) {
            log.error("{} retrieval failed for request {}: {}", sourceName,
                    request.getRequestId(), e.getMessage());
            warnings.add(sourceName + " retrieval failed: " + e.getMessage());
            logService.log(request, sourceName + "_RETRIEVAL", "FAILED",
                    e.getMessage(), System.currentTimeMillis() - start);

            LandRecordResponse failedResponse = new LandRecordResponse(
                    sourceName, "FAILED", null, null, null, null, false, java.time.Instant.now());
            saveLandRecord(request, failedResponse);
            return failedResponse;
        }
    }

    private ParcelInformation saveParcelInfo(LandRequest request, GisIdentifyResponse gis) {
        ParcelInformation info = new ParcelInformation();
        info.setLandRequest(request);
        info.setMatched(gis.matched());
        info.setMatchConfidence(gis.matchConfidence());
        info.setSurveyNumber(gis.surveyNumber());
        info.setHissaNumber(gis.hissaNumber());
        info.setParcelId(gis.parcelId());
        info.setVillage(gis.village());
        info.setHobli(gis.hobli());
        info.setTaluk(gis.taluk());
        info.setDistrict(gis.district());
        info.setState(gis.state());
        info.setApproximateAreaSqMeters(gis.approximateAreaSqMeters());
        info.setGisSource(gis.gisSource());
        info.setNote(gis.note());
        return parcelInfoRepository.save(info);
    }

    private void saveLandRecord(LandRequest request, LandRecordResponse response) {
        LandRecord record = new LandRecord();
        record.setLandRequest(request);
        record.setSourceName(response.sourceName());
        record.setSourceStatus(LandRecord.SourceStatus.valueOf(response.sourceStatus()));
        record.setOwnerSummary(response.ownerSummary());
        record.setKhataNumber(response.khataNumber());
        record.setLandClassification(response.landClassification());
        record.setExtentDisplay(response.extentDisplay());
        record.setSensitiveFieldsRedacted(response.sensitiveFieldsRedacted());
        landRecordRepository.save(record);
    }

    private LandResultResponse buildResult(LandRequest req, GisIdentifyResponse gis,
                                            List<LandRecordResponse> records, List<String> warnings) {
        LandResultResponse.PhotoInfo photoInfo = null;
        if (!req.getImages().isEmpty()) {
            UploadedImage img = req.getImages().get(0);
            photoInfo = new LandResultResponse.PhotoInfo(
                    img.getOriginalFilename(), img.getContentType(), img.getFileSizeBytes(),
                    img.isExifGpsPresent(), img.getUploadedAt());
        }

        LandResultResponse.LocationInfo locationInfo = new LandResultResponse.LocationInfo(
                req.getLatitude(), req.getLongitude(), req.getAltitudeMeters(),
                req.getAccuracyMeters(), req.getCoordinateSource(),
                req.getCaptureTimestamp(), req.isLocationValidated());

        List<LandResultResponse.ProcessingStepInfo> logEntries = req.getProcessingLogs().stream()
                .map(pl -> new LandResultResponse.ProcessingStepInfo(
                        pl.getStepName(), pl.getStatus(), pl.getMessage(),
                        pl.getDurationMs(), pl.getCreatedAt()))
                .toList();

        return new LandResultResponse(
                req.getRequestId(), req.getStatus().name(), photoInfo, locationInfo,
                gis, records, warnings.isEmpty() ? null : warnings, logEntries,
                req.getCreatedAt(), req.getUpdatedAt());
    }
}
