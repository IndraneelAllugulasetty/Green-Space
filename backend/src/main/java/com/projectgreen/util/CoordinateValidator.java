package com.projectgreen.util;

import com.projectgreen.exception.InvalidCoordinatesException;

public final class CoordinateValidator {

    private CoordinateValidator() {}

    public static void validate(Double latitude, Double longitude) {
        if (latitude == null || longitude == null) {
            throw new InvalidCoordinatesException("Both latitude and longitude are required");
        }
        if (latitude < -90.0 || latitude > 90.0) {
            throw new InvalidCoordinatesException("Latitude must be between -90 and 90, got: " + latitude);
        }
        if (longitude < -180.0 || longitude > 180.0) {
            throw new InvalidCoordinatesException("Longitude must be between -180 and 180, got: " + longitude);
        }
    }

    public static boolean isWithinKarnataka(double latitude, double longitude) {
        return latitude >= 11.5 && latitude <= 18.5
                && longitude >= 74.0 && longitude <= 78.5;
    }
}
