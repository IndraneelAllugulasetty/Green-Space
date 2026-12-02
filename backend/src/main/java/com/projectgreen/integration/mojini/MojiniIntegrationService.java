package com.projectgreen.integration.mojini;

import com.projectgreen.dto.response.LandRecordResponse;

/**
 * Contract for retrieving survey and land-measurement data from Karnataka Mojini system.
 */
public interface MojiniIntegrationService {

    LandRecordResponse fetchSurveyData(String surveyNumber, String village,
                                        String taluk, String district);
}
