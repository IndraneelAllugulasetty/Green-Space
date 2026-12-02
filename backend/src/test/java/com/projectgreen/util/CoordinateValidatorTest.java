package com.projectgreen.util;

import com.projectgreen.exception.InvalidCoordinatesException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoordinateValidatorTest {

    @Test
    void validate_validCoordinates_noException() {
        assertDoesNotThrow(() -> CoordinateValidator.validate(12.2958, 76.6394));
    }

    @Test
    void validate_boundaries_noException() {
        assertDoesNotThrow(() -> CoordinateValidator.validate(90.0, 180.0));
        assertDoesNotThrow(() -> CoordinateValidator.validate(-90.0, -180.0));
        assertDoesNotThrow(() -> CoordinateValidator.validate(0.0, 0.0));
    }

    @Test
    void validate_latitudeTooHigh_throws() {
        assertThrows(InvalidCoordinatesException.class,
                () -> CoordinateValidator.validate(90.1, 76.0));
    }

    @Test
    void validate_longitudeTooLow_throws() {
        assertThrows(InvalidCoordinatesException.class,
                () -> CoordinateValidator.validate(12.0, -180.1));
    }

    @Test
    void validate_nullValues_throws() {
        assertThrows(InvalidCoordinatesException.class,
                () -> CoordinateValidator.validate(null, 76.0));
        assertThrows(InvalidCoordinatesException.class,
                () -> CoordinateValidator.validate(12.0, null));
    }

    @Test
    void isWithinKarnataka_insideKarnataka_returnsTrue() {
        assertTrue(CoordinateValidator.isWithinKarnataka(12.2958, 76.6394));  // Mysuru
        assertTrue(CoordinateValidator.isWithinKarnataka(12.9716, 77.5946));  // Bengaluru
        assertTrue(CoordinateValidator.isWithinKarnataka(15.3647, 75.1240));  // Hubli
    }

    @Test
    void isWithinKarnataka_outsideKarnataka_returnsFalse() {
        assertFalse(CoordinateValidator.isWithinKarnataka(28.6139, 77.2090)); // Delhi
        assertFalse(CoordinateValidator.isWithinKarnataka(13.0827, 80.2707)); // Chennai
    }
}
