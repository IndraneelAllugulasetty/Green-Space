package com.projectgreen.integration.ekhata;

import com.projectgreen.dto.response.LandRecordResponse;

/**
 * Contract for retrieving property records from Karnataka e-Khata system (urban properties).
 */
public interface EKhataIntegrationService {

    LandRecordResponse fetchPropertyData(String surveyNumber, String village,
                                          String taluk, String district);
}
