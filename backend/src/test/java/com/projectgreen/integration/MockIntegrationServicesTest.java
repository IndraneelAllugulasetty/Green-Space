package com.projectgreen.integration;

import com.projectgreen.dto.response.GisIdentifyResponse;
import com.projectgreen.dto.response.LandRecordResponse;
import com.projectgreen.integration.bhoomi.MockBhoomiIntegrationService;
import com.projectgreen.integration.ekhata.MockEKhataIntegrationService;
import com.projectgreen.integration.gis.MockGisIntegrationService;
import com.projectgreen.integration.mojini.MockMojiniIntegrationService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MockIntegrationServicesTest {

    private final MockGisIntegrationService gisService = new MockGisIntegrationService();
    private final MockBhoomiIntegrationService bhoomiService = new MockBhoomiIntegrationService();
    private final MockMojiniIntegrationService mojiniService = new MockMojiniIntegrationService();
    private final MockEKhataIntegrationService eKhataService = new MockEKhataIntegrationService();

    @Test
    void gis_karnatakaCoordinates_returnsMatch() {
        GisIdentifyResponse response = gisService.identifyParcel(12.2958, 76.6394);

        assertTrue(response.matched());
        assertNotNull(response.surveyNumber());
        assertEquals("Karnataka", response.state());
        assertNotNull(response.note());
        assertTrue(response.note().contains("MOCK"));
    }

    @Test
    void gis_outsideKarnataka_returnsNoMatch() {
        GisIdentifyResponse response = gisService.identifyParcel(28.6139, 77.2090);

        assertFalse(response.matched());
    }

    @Test
    void bhoomi_validSurvey_returnsRecord() {
        LandRecordResponse response = bhoomiService.fetchRtcRecord(
                "142", "3A", "Hootagalli", "Mysuru", "Mysuru");

        assertEquals("BHOOMI", response.sourceName());
        assertEquals("AVAILABLE", response.sourceStatus());
        assertNotNull(response.khataNumber());
    }

    @Test
    void mojini_validSurvey_returnsRecord() {
        LandRecordResponse response = mojiniService.fetchSurveyData(
                "142", "Hootagalli", "Mysuru", "Mysuru");

        assertEquals("MOJINI", response.sourceName());
        assertEquals("AVAILABLE", response.sourceStatus());
    }

    @Test
    void eKhata_ruralParcel_returnsNotApplicable() {
        LandRecordResponse response = eKhataService.fetchPropertyData(
                "142", "Hootagalli", "Mysuru", "Mysuru");

        assertEquals("EKHATA", response.sourceName());
        assertEquals("NOT_APPLICABLE", response.sourceStatus());
    }

    @Test
    void eKhata_urbanBengaluruParcel_returnsAvailable() {
        LandRecordResponse response = eKhataService.fetchPropertyData(
                "78", "Devanahalli", "Bengaluru North", "Bengaluru Urban");

        assertEquals("EKHATA", response.sourceName());
        assertEquals("AVAILABLE", response.sourceStatus());
    }
}
