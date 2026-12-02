package com.projectgreen.integration.bhoomi;

import com.projectgreen.dto.response.LandRecordResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Mock Bhoomi adapter returning representative RTC land-record data.
 * Replace with real integration when authorized Bhoomi API access is available.
 */
@Service
public class MockBhoomiIntegrationService implements BhoomiIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(MockBhoomiIntegrationService.class);

    @Override
    public LandRecordResponse fetchRtcRecord(String surveyNumber, String hissaNumber,
                                              String village, String taluk, String district) {
        log.info("[MOCK BHOOMI] Fetching RTC for survey {}/{} in {}, {}, {}",
                surveyNumber, hissaNumber, village, taluk, district);

        return new LandRecordResponse(
                "BHOOMI",
                "AVAILABLE",
                "[MOCK] Registered owner name redacted for privacy",
                "KHA-" + surveyNumber + "-" + village.substring(0, Math.min(3, village.length())).toUpperCase(),
                "Agricultural – Dry Land",
                "1 Acre 20 Guntas",
                true,
                Instant.now()
        );
    }
}
