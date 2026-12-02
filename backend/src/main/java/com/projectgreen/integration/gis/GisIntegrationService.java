package com.projectgreen.integration.gis;

import com.projectgreen.dto.response.GisIdentifyResponse;

/**
 * Contract for the GIS parcel identification module.
 * <p>
 * The GIS developer should implement this interface and register it as a Spring bean.
 * Until the real GIS module is ready, {@link MockGisIntegrationService} provides realistic
 * mock data for Karnataka.
 */
public interface GisIntegrationService {

    /**
     * Attempt to identify the land parcel at the given GPS coordinates.
     *
     * @param latitude  WGS-84 latitude
     * @param longitude WGS-84 longitude
     * @return identification result (may indicate no match)
     */
    GisIdentifyResponse identifyParcel(double latitude, double longitude);
}
