package com.projectgreen.integration.bhoomi;

import com.projectgreen.dto.response.LandRecordResponse;

/**
 * Contract for retrieving land records from the Karnataka Bhoomi system (RTC records).
 * The land-data integration developer should implement this interface.
 */
public interface BhoomiIntegrationService {

    LandRecordResponse fetchRtcRecord(String surveyNumber, String hissaNumber,
                                       String village, String taluk, String district);
}
