package com.projectgreen.integration.ekhata;

import com.projectgreen.dto.response.LandRecordResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Mock e-Khata adapter. Returns NOT_APPLICABLE for rural parcels, mock data for urban.
 */
@Service
public class MockEKhataIntegrationService implements EKhataIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(MockEKhataIntegrationService.class);

    @Override
    public LandRecordResponse fetchPropertyData(String surveyNumber, String village,
                                                 String taluk, String district) {
        log.info("[MOCK E-KHATA] Fetching property data for {} in {}, {}, {}",
                surveyNumber, village, taluk, district);

        // e-Khata is primarily for urban properties; simulate NOT_APPLICABLE for most parcels
        boolean isUrban = district != null && (
                district.toLowerCase().contains("bengaluru")
                || district.toLowerCase().contains("bangalore"));

        if (isUrban) {
            return new LandRecordResponse(
                    "EKHATA",
                    "AVAILABLE",
                    "[MOCK] Urban property owner — details redacted",
                    null,
                    "Residential",
                    "30x40 site (1200 sq.ft)",
                    true,
                    Instant.now()
            );
        }

        return new LandRecordResponse(
                "EKHATA",
                "NOT_APPLICABLE",
                null, null, null, null, false,
                Instant.now()
        );
    }
}
