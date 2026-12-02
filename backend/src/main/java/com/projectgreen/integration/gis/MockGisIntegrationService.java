package com.projectgreen.integration.gis;

import com.projectgreen.dto.response.GisIdentifyResponse;
import com.projectgreen.util.CoordinateValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Mock GIS integration service providing realistic Karnataka cadastral data.
 * <p>
 * Replace this with the real implementation when the GIS module is ready.
 * This mock simulates parcel identification based on GPS coordinates within Karnataka.
 */
@Service
public class MockGisIntegrationService implements GisIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(MockGisIntegrationService.class);

    @Override
    public GisIdentifyResponse identifyParcel(double latitude, double longitude) {
        log.info("[MOCK GIS] Identifying parcel at ({}, {})", latitude, longitude);

        if (!CoordinateValidator.isWithinKarnataka(latitude, longitude)) {
            return new GisIdentifyResponse(
                    false, "APPROXIMATE_LOCATION_ONLY",
                    null, null, null, null, null, null, null, null,
                    null, false, "MOCK_GIS",
                    "Coordinates are outside Karnataka. Parcel identification is not available for this location.",
                    Instant.now());
        }

        // Simulate different areas of Karnataka
        String village, hobli, taluk, district, surveyNumber, hissaNumber;
        double area;

        if (latitude >= 12.0 && latitude <= 13.5 && longitude >= 76.0 && longitude <= 77.8) {
            // Mysuru / Mandya region
            village = "Hootagalli";
            hobli = "Kasaba";
            taluk = "Mysuru";
            district = "Mysuru";
            surveyNumber = "142";
            hissaNumber = "3A";
            area = 4046.86; // approx 1 acre
        } else if (latitude >= 12.5 && latitude <= 13.5 && longitude >= 77.0 && longitude <= 78.0) {
            // Bengaluru region
            village = "Devanahalli";
            hobli = "Devanahalli";
            taluk = "Bengaluru North";
            district = "Bengaluru Urban";
            surveyNumber = "78";
            hissaNumber = "1";
            area = 2023.43;
        } else if (latitude >= 14.0 && latitude <= 16.0 && longitude >= 74.5 && longitude <= 76.5) {
            // Dharwad / Belgaum region
            village = "Hubli";
            hobli = "Hubli";
            taluk = "Hubli-Dharwad";
            district = "Dharwad";
            surveyNumber = "256";
            hissaNumber = "2B";
            area = 8093.71;
        } else {
            // General Karnataka location
            village = "Koppalu";
            hobli = "Kasaba";
            taluk = "Mandya";
            district = "Mandya";
            surveyNumber = "315";
            hissaNumber = "1A";
            area = 6070.28;
        }

        String parcelId = district.substring(0, 3).toUpperCase() + "-" + surveyNumber + "/" + hissaNumber;

        return new GisIdentifyResponse(
                true,
                "PROXIMATE_PARCEL",
                surveyNumber,
                hissaNumber,
                parcelId,
                village,
                hobli,
                taluk,
                district,
                "Karnataka",
                area,
                true,
                "MOCK_GIS_v1.0",
                "MOCK DATA – This is simulated parcel data for development. "
                        + "GPS coordinates identify an approximate location, not a legal parcel boundary.",
                Instant.now()
        );
    }
}
