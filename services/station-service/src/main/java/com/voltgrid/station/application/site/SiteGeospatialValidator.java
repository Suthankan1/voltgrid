package com.voltgrid.station.application.site;

import com.voltgrid.station.domain.site.SiteGeospatialCoordinates;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Validates CORE-02 geospatial inputs. Does not invent coordinates or mark unknown as verified.
 */
@Component
public class SiteGeospatialValidator {

    private static final BigDecimal MIN_LAT = new BigDecimal("-90");
    private static final BigDecimal MAX_LAT = new BigDecimal("90");
    private static final BigDecimal MIN_LON = new BigDecimal("-180");
    private static final BigDecimal MAX_LON = new BigDecimal("180");

    public void validate(SiteGeospatialCoordinates coordinates) {
        if (coordinates == null || coordinates.isUnknown()) {
            return;
        }
        if (coordinates.latitude() == null || coordinates.longitude() == null) {
            throw new IllegalArgumentException("latitude and longitude must both be present or both unknown");
        }
        if (coordinates.latitude().compareTo(MIN_LAT) < 0 || coordinates.latitude().compareTo(MAX_LAT) > 0) {
            throw new IllegalArgumentException("latitude out of range [-90, 90]");
        }
        if (coordinates.longitude().compareTo(MIN_LON) < 0 || coordinates.longitude().compareTo(MAX_LON) > 0) {
            throw new IllegalArgumentException("longitude out of range [-180, 180]");
        }
    }
}
