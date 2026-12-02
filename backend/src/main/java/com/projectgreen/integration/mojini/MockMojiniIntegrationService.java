package com.projectgreen.integration.mojini;

import com.projectgreen.dto.response.LandRecordResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Mock Mojini adapter returning representative land-survey data.
 */
@Service
public class MockMojiniIntegrationService implements MojiniIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(MockMojiniIntegrationService.class);

    @Override
    public LandRecordResponse fetchSurveyData(String surveyNumber, String village,
                                               String taluk, String district) {
        log.info("[MOCK MOJINI] Fetching survey data for {} in {}, {}, {}",
                surveyNumber, village, taluk, district);

        return new LandRecordResponse(
                "MOJINI",
                "AVAILABLE",
                null,
                null,
                null,
                "Measured area: 4046.86 sq.m (approx 1 Acre)",
                false,
                Instant.now()
        );
    }
}
